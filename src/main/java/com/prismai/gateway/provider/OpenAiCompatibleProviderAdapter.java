package com.prismai.gateway.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.api.ChatCompletionRequest;
import com.prismai.gateway.config.GatewayConfig;
import com.prismai.gateway.config.PrismProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Component
public class OpenAiCompatibleProviderAdapter implements ProviderAdapter {
    private final WebClient client; private final GatewayConfig config; private final PrismProperties properties; private final ObjectMapper mapper;
    public OpenAiCompatibleProviderAdapter(WebClient providerWebClient,GatewayConfig config,PrismProperties properties,ObjectMapper mapper){
        this.client=providerWebClient;this.config=config;this.properties=properties;this.mapper=mapper;
    }
    private GatewayConfig.Provider provider(String model){
        GatewayConfig.Provider p=config.providerFor(model);
        if(p==null) throw new IllegalArgumentException("No provider configured for model "+model);
        return p;
    }
    private Map<String,Object> body(String model,ChatCompletionRequest request,boolean stream){
        Map<String,Object> body=new HashMap<>();body.put("model",model);body.put("messages",request.messages());
        body.put("stream",stream);body.put("max_tokens",request.maxTokens());
        if(request.temperature()!=null)body.put("temperature",request.temperature());return body;
    }
    @Override public ProviderResult complete(String model,ChatCompletionRequest request){
        GatewayConfig.Provider p=provider(model);
        JsonNode json=client.post().uri(p.baseUrl()+"/chat/completions")
                .header("Authorization","Bearer "+p.apiKey()).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body(model,request,false)).retrieve().bodyToMono(JsonNode.class)
                .timeout(Duration.ofMillis(properties.providerTimeoutMs())).block();
        if(json==null)throw new IllegalStateException("Provider returned an empty response");
        JsonNode usage=json.path("usage");
        return new ProviderResult(json,p.name(),model,usage.path("prompt_tokens").asInt(),usage.path("completion_tokens").asInt());
    }
    @Override public Flux<String> stream(String model,ChatCompletionRequest request){
        GatewayConfig.Provider p=provider(model);
        return client.post().uri(p.baseUrl()+"/chat/completions")
                .header("Authorization","Bearer "+p.apiKey()).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM).bodyValue(body(model,request,true))
                .retrieve().bodyToFlux(String.class).timeout(Duration.ofMillis(properties.providerTimeoutMs()));
    }
}
