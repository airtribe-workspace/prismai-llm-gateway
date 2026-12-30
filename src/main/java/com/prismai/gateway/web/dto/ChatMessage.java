package com.prismai.gateway.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatMessage(@NotBlank String role, String content) {}
