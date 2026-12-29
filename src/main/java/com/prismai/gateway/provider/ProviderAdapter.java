package com.prismai.gateway.provider;
import com.prismai.gateway.api.ChatCompletionRequest;
import reactor.core.publisher.Flux;
public interface ProviderAdapter {
    ProviderResult complete(String model,ChatCompletionRequest request);
    Flux<String> stream(String model,ChatCompletionRequest request);
}
