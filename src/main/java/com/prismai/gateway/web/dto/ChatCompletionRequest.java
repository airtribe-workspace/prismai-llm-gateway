package com.prismai.gateway.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Objects;

public record ChatCompletionRequest(
        @NotBlank @Size(max = 100) String model,
        @NotEmpty List<@NotNull @Valid ChatMessage> messages,
        Boolean stream,
        @JsonProperty("max_tokens") Integer maxTokens,
        Double temperature) {
    private static final int DEFAULT_MAX_TOKENS = 256;
    private static final int MAX_TOKENS_LIMIT = 4096;

    public boolean streaming() {
        return Boolean.TRUE.equals(stream);
    }

    public int effectiveMaxTokens() {
        return maxTokens == null ? DEFAULT_MAX_TOKENS : Math.clamp(maxTokens, 1, MAX_TOKENS_LIMIT);
    }

    public String lastUserPrompt() {
        return messages.reversed().stream()
                .filter(message -> "user".equals(message.role()))
                .findFirst()
                .map(message -> Objects.toString(message.content(), ""))
                .orElse("");
    }
}
