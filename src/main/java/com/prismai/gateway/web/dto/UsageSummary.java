package com.prismai.gateway.web.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.prismai.gateway.domain.MonthlyUsage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@JsonNaming(SnakeCaseStrategy.class)
public record UsageSummary(String key, LocalDate from, LocalDate to, long requests, long promptTokens,
                           long completionTokens, BigDecimal costUsd, long cacheHits) {
    public static UsageSummary of(String key, YearMonth month, MonthlyUsage usage) {
        return new UsageSummary(key, month.atDay(1), month.atEndOfMonth(), usage.getRequestCount(),
                usage.getPromptTokens(), usage.getCompletionTokens(), usage.getCostUsd(), usage.getCacheHits());
    }
}
