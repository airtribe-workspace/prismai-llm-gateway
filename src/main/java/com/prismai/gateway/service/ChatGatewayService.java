package com.prismai.gateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.api.*;
import com.prismai.gateway.config.GatewayConfig;
import com.prismai.gateway.domain.RequestLog;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.provider.*;
import com.prismai.gateway.repository.RequestLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class ChatGatewayService {
    private final AuthenticationService auth; private final RateLimitService limiter; private final UsageService usage;
    private final GatewayConfig config; private final PromptClassifier classifier; private final SemanticCacheService cache;
    private final ProviderAdapter provider; private final CostCalculator costs; private final RequestLogRepository logs; private final ObjectMapper mapper;
    public ChatGatewayService(AuthenticationService auth,RateLimitService limiter,UsageService usage,GatewayConfig config,
            PromptClassifier classifier,SemanticCacheService cache,ProviderAdapter provider,CostCalculator costs,
            RequestLogRepository logs,ObjectMapper mapper){
        this.auth=auth;this.limiter=limiter;this.usage=usage;this.config=config;this.classifier=classifier;
        this.cache=cache;this.provider=provider;this.costs=costs;this.logs=logs;this.mapper=mapper;
    }
    public TenantKey authenticate(String header){return auth.authenticate(header);}
    public GatewayReply complete(TenantKey tenant,ChatCompletionRequest request){
        long start=System.nanoTime();String id="prism-"+UUID.randomUUID();RequestLog log=new RequestLog(id,tenant.getVirtualKey(),request.model());
        logs.save(log);
        try{
            if(!tenant.getModelAllowlist().contains(request.model()))
                throw new PrismException(HttpStatus.FORBIDDEN,"model_not_allowed","Model alias is not allowed for this virtual key");
            limiter.admit(tenant);usage.checkBudget(tenant);
            String prompt=lastUserPrompt(request);
            PromptClassifier.Decision decision=request.model().equals("auto")?classifier.classify(prompt):new PromptClassifier.Decision(request.model(),"explicit model alias");
            String tier=decision.tier();
            if(!List.of("fast","smart").contains(tier) && !config.root().path("model_aliases").has(tier))
                throw new PrismException(HttpStatus.NOT_FOUND,"not_found_error","Unknown model alias: "+request.model());
            Optional<String> cached=cache.find(tenant,tier,prompt);
            if(cached.isPresent()){
                JsonNode payload=mapper.readTree(cached.get());
                usage.record(tenant.getVirtualKey(),0,0,BigDecimal.ZERO,true);
                log.complete(null,null,"cache_hit",0,0,BigDecimal.ZERO,"hit",false,decision.reason(),0,elapsed(start));
                logs.save(log);
                return new GatewayReply(payload,null,"hit",false,BigDecimal.ZERO,id);
            }
            List<String> chain=config.chain(tier);if(chain.isEmpty())throw new PrismException(HttpStatus.NOT_FOUND,"not_found_error","No route configured for "+tier);
            Exception last=null;int retries=0;
            for(int i=0;i<chain.size();i++){
                String model=chain.get(i);String providerName=config.providerFor(model).name();
                for(int attempt=0;attempt<3;attempt++){
                    try{
                        ProviderResult result=provider.complete(model,request);
                        BigDecimal cost=costs.calculate(model,result.promptTokens(),result.completionTokens());
                        usage.record(tenant.getVirtualKey(),result.promptTokens(),result.completionTokens(),cost,false);
                        cache.store(tenant,tier,prompt,result.response());
                        boolean fallback=i>0;
                        log.complete(result.provider(),model,"ok",result.promptTokens(),result.completionTokens(),cost,"miss",fallback,decision.reason(),retries,elapsed(start));
                        logs.save(log);
                        return new GatewayReply(result.response(),result.provider()+"/"+model,"miss",fallback,cost,id);
                    }catch(Exception e){
                        last=e;retries++;
                        if(attempt<2) try{Thread.sleep(100L*(1L<<attempt));}catch(InterruptedException ie){Thread.currentThread().interrupt();}
                    }
                }
            }
            throw new PrismException(HttpStatus.BAD_GATEWAY,"upstream_error","All configured providers failed: "+safe(last));
        }catch(PrismException e){log.reject("rejected_"+e.code(),elapsed(start));logs.save(log);throw e;}
        catch(Exception e){log.reject("upstream_error",elapsed(start));logs.save(log);throw new PrismException(HttpStatus.BAD_GATEWAY,"upstream_error",safe(e));}
    }
    public StreamReply stream(TenantKey tenant,ChatCompletionRequest request){
        if(!tenant.getModelAllowlist().contains(request.model()))throw new PrismException(HttpStatus.FORBIDDEN,"model_not_allowed","Model alias is not allowed for this virtual key");
        limiter.admit(tenant);usage.checkBudget(tenant);
        String prompt=lastUserPrompt(request);PromptClassifier.Decision decision=request.model().equals("auto")?classifier.classify(prompt):new PromptClassifier.Decision(request.model(),"explicit model alias");
        String tier=decision.tier();List<String> chain=config.chain(tier);
        if(chain.isEmpty())throw new PrismException(HttpStatus.NOT_FOUND,"not_found_error","Unknown model alias: "+request.model());
        // Streaming is passed through as provider SSE frames. Each provider call has an upstream timeout.
        // To avoid buffering, this starter selects the first provider; if it errors before headers, client sees an SSE error.
        String model=chain.get(0);GatewayConfig.Provider p=config.providerFor(model);
        Flux<String> stream=provider.stream(model,request);
        String id="prism-"+UUID.randomUUID();long start=System.nanoTime();
        RequestLog log=new RequestLog(id,tenant.getVirtualKey(),request.model());logs.save(log);
        return new StreamReply(stream,p.name()+"/"+model,id,log,start,tenant.getVirtualKey(),model,decision.reason());
    }
    public void finishStream(StreamReply reply,int promptTokens,int completionTokens){
        BigDecimal cost=costs.calculate(reply.model(),promptTokens,completionTokens);
        usage.record(reply.key(),promptTokens,completionTokens,cost,false);
        reply.log().complete(null,reply.model(),"ok",promptTokens,completionTokens,cost,"miss",false,reply.reason(),0,elapsed(reply.start()));
        logs.save(reply.log());
    }
    private String lastUserPrompt(ChatCompletionRequest request){
        for(int i=request.messages().size()-1;i>=0;i--)if("user".equals(request.messages().get(i).role()))return Objects.toString(request.messages().get(i).content(),"");
        return "";
    }
    private long elapsed(long start){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start);}
    private String safe(Throwable e){return e==null?"Unknown upstream error":e.getClass().getSimpleName()+" (provider details redacted)";}
    public record GatewayReply(JsonNode body,String provider,String cache,boolean fallback,BigDecimal cost,String requestId){}
    public record StreamReply(Flux<String> body,String provider,String requestId,RequestLog log,long start,String key,String model,String reason){}
}
