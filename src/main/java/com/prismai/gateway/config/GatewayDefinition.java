package com.prismai.gateway.config;

import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.List;
import java.util.Map;

@JsonNaming(SnakeCaseStrategy.class)
public record GatewayDefinition(List<Provider> providers, Map<String, Alias> modelAliases, Retry retry) {

    @JsonNaming(SnakeCaseStrategy.class)
    public record Provider(String name, String baseUrl, String apiKey) {}

    @JsonNaming(SnakeCaseStrategy.class)
    public record Alias(String primary, List<String> fallbacks, Map<String, String> routeByDifficulty) {}

    @JsonNaming(SnakeCaseStrategy.class)
    public record Retry(int maxAttempts, long initialBackoffMs, double backoffMultiplier) {}
}
