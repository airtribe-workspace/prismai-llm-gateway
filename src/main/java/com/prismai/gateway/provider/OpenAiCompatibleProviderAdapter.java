package com.prismai.gateway.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.config.GatewayDefinition.Provider;
import com.prismai.gateway.config.PrismProperties;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Component
public class OpenAiCompatibleProviderAdapter implements ProviderAdapter {
    private final WebClient client;
    private final GatewayCatalog catalog;
    private final Duration timeout;

    public OpenAiCompatibleProviderAdapter(WebClient providerWebClient, GatewayCatalog catalog, PrismProperties properties) {
        this.client = providerWebClient;
        this.catalog = catalog;
        this.timeout = Duration.ofMillis(properties.providerTimeoutMs());
    }

    @Override
    public ProviderResult complete(String model, ChatCompletionRequest request) {
        Provider provider = catalog.providerFor(model);
        JsonNode response = post(provider, model, request, false)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .timeout(timeout)
                .block();
        if (response == null) {
            throw new IllegalStateException("Provider returned an empty response");
        }
        JsonNode usage = response.path("usage");
        return new ProviderResult(response, provider.name(), model,
                usage.path("prompt_tokens").asInt(), usage.path("completion_tokens").asInt());
    }

    @Override
    public Flux<String> stream(String model, ChatCompletionRequest request) {
        return post(catalog.providerFor(model), model, request, true)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve()
                .bodyToFlux(String.class)
                .timeout(timeout);
    }

    private WebClient.RequestBodySpec post(Provider provider, String model, ChatCompletionRequest request, boolean stream) {
        WebClient.RequestBodySpec spec = client.post()
                .uri(provider.baseUrl() + "/chat/completions")
                .headers(headers -> headers.setBearerAuth(provider.apiKey()))
                .contentType(MediaType.APPLICATION_JSON);
        spec.bodyValue(payload(model, request, stream));
        return spec;
    }

    private Map<String, Object> payload(String model, ChatCompletionRequest request, boolean stream) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", model);
        payload.put("messages", request.messages());
        payload.put("max_tokens", request.effectiveMaxTokens());
        payload.put("stream", stream);
        if (stream) {
            payload.put("stream_options", Map.of("include_usage", true));
        }
        if (request.temperature() != null) {
            payload.put("temperature", request.temperature());
        }
        return payload;
    }
}
