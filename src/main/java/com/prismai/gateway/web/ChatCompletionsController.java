package com.prismai.gateway.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.service.AuthenticationService;
import com.prismai.gateway.service.ChatGatewayService;
import com.prismai.gateway.service.ChatGatewayService.ChatReply;
import com.prismai.gateway.service.ChatGatewayService.ChatStream;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import com.prismai.gateway.web.filter.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/v1")
public class ChatCompletionsController {
    private static final String PROVIDER_HEADER = "x-prism-provider";
    private static final String CACHE_HEADER = "x-prism-cache";
    private static final String FALLBACK_HEADER = "x-prism-fallback";
    private static final String COST_HEADER = "x-prism-cost-usd";

    private final AuthenticationService authentication;
    private final ChatGatewayService gateway;
    private final ChatStreamWriter streamWriter;

    public ChatCompletionsController(AuthenticationService authentication, ChatGatewayService gateway,
                                     ChatStreamWriter streamWriter) {
        this.authentication = authentication;
        this.gateway = gateway;
        this.streamWriter = streamWriter;
    }

    @PostMapping(value = "/chat/completions", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JsonNode> complete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ChatCompletionRequest request, HttpServletResponse response) throws IOException {
        TenantKey tenant = authentication.authenticate(authorization);
        String requestId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (request.streaming()) {
            stream(gateway.stream(tenant, request, requestId), response);
            return null;
        }
        return reply(gateway.complete(tenant, request, requestId));
    }

    private ResponseEntity<JsonNode> reply(ChatReply reply) {
        return ResponseEntity.ok()
                .header(PROVIDER_HEADER, reply.provider())
                .header(CACHE_HEADER, reply.cacheHit() ? "hit" : "miss")
                .header(FALLBACK_HEADER, Boolean.toString(reply.fallbackUsed()))
                .header(COST_HEADER, reply.cost().toPlainString())
                .body(reply.body());
    }

    private void stream(ChatStream stream, HttpServletResponse response) throws IOException {
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
        response.setHeader(PROVIDER_HEADER, stream.provider());
        response.setHeader(CACHE_HEADER, "miss");
        response.setHeader(FALLBACK_HEADER, "false");
        streamWriter.write(stream, response.getOutputStream());
    }
}
