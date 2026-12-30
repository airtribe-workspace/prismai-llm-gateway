package com.prismai.gateway.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "monthly_usage")
public class MonthlyUsage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String virtualKey;

    @Column(nullable = false, length = 7)
    private String monthKey;

    @Column(nullable = false)
    private long requestCount;

    @Column(nullable = false)
    private long promptTokens;

    @Column(nullable = false)
    private long completionTokens;

    @Column(nullable = false, precision = 18, scale = 10)
    private BigDecimal costUsd = BigDecimal.ZERO;

    @Column(nullable = false)
    private long cacheHits;

    protected MonthlyUsage() {
    }

    public MonthlyUsage(String virtualKey, String monthKey) {
        this.virtualKey = virtualKey;
        this.monthKey = monthKey;
    }

    public long getRequestCount() {
        return requestCount;
    }

    public long getPromptTokens() {
        return promptTokens;
    }

    public long getCompletionTokens() {
        return completionTokens;
    }

    public BigDecimal getCostUsd() {
        return costUsd;
    }

    public long getCacheHits() {
        return cacheHits;
    }
}
