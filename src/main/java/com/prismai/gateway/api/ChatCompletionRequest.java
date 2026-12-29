package com.prismai.gateway.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

public record ChatCompletionRequest(
        @NotBlank String model,
        @NotEmpty List<@Valid ChatMessage> messages,
        Boolean stream,
        Integer max_tokens,
        Double temperature,
        Map<String,Object> metadata
) {
    public boolean streaming(){ return Boolean.TRUE.equals(stream); }
    public int maxTokens(){ return max_tokens == null ? 256 : Math.max(1, Math.min(max_tokens, 4096)); }
}
