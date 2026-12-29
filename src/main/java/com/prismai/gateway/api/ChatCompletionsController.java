package com.prismai.gateway.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.service.ChatGatewayService;
import com.prismai.gateway.service.PrismException;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/v1")
public class ChatCompletionsController {
    private final ChatGatewayService gateway;private final ObjectMapper mapper;
    public ChatCompletionsController(ChatGatewayService gateway,ObjectMapper mapper){this.gateway=gateway;this.mapper=mapper;}
    @PostMapping(value="/chat/completions",consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> complete(@RequestHeader(value="Authorization",required=false) String authorization,
                                       @Valid @RequestBody ChatCompletionRequest request){
        TenantKey tenant=gateway.authenticate(authorization);
        if(request.streaming())return stream(tenant,request);
        ChatGatewayService.GatewayReply reply=gateway.complete(tenant,request);
        HttpHeaders h=headers(reply.provider(),reply.cache(),reply.fallback(),reply.cost().toPlainString());
        return new ResponseEntity<>(reply.body(),h,HttpStatus.OK);
    }
    private ResponseEntity<StreamingResponseBody> stream(TenantKey tenant,ChatCompletionRequest request){
        ChatGatewayService.StreamReply reply=gateway.stream(tenant,request);
        StreamingResponseBody body=output->{
            AtomicInteger prompt=new AtomicInteger(),completion=new AtomicInteger();
            try{
                reply.body().toStreamable().forEach(frame->{
                    try{
                        Matcher p=Pattern.compile("\\\"prompt_tokens\\\"\\s*:\\s*(\\d+)").matcher(frame);
                        Matcher c=Pattern.compile("\\\"completion_tokens\\\"\\s*:\\s*(\\d+)").matcher(frame);
                        if(p.find())prompt.set(Integer.parseInt(p.group(1)));
                        if(c.find())completion.set(Integer.parseInt(c.group(1)));
                        output.write(("data: "+frame+"\n\n").getBytes(StandardCharsets.UTF_8));output.flush();
                    }catch(Exception e){throw new RuntimeException(e);}
                });
                gateway.finishStream(reply,prompt.get(),completion.get());
                output.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));output.flush();
            }catch(Exception e){
                String error="data: {\"error\":{\"type\":\"stream_error\",\"message\":\"Upstream stream failed\"}}\n\n";
                output.write(error.getBytes(StandardCharsets.UTF_8));output.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));output.flush();
            }
        };
        HttpHeaders h=headers(reply.provider(),"miss",false,null);h.setContentType(MediaType.TEXT_EVENT_STREAM);h.setCacheControl(CacheControl.noCache());
        return new ResponseEntity<>(body,h,HttpStatus.OK);
    }
    private HttpHeaders headers(String provider,String cache,boolean fallback,String cost){
        HttpHeaders h=new HttpHeaders();h.set("x-prism-provider",provider==null?"cache":provider);
        h.set("x-prism-cache",cache);h.set("x-prism-fallback",Boolean.toString(fallback));
        if(cost!=null)h.set("x-prism-cost-usd",cost);return h;
    }
}
