package com.prismai.gateway.provider;

import com.fasterxml.jackson.databind.JsonNode;

public record ProviderResult(JsonNode response, String provider, String model, int promptTokens, int completionTokens) {}
