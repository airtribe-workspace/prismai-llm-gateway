package com.prismai.gateway.api;
import jakarta.validation.constraints.NotBlank;
public record ChatMessage(@NotBlank String role, String content) {}
