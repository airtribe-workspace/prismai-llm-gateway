package com.prismai.gateway.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "request_logs")
public class RequestLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String requestId;

    @Column(nullable = false, length = 160)
    private String virtualKey;

    @Column(nullable = false, length = 100)
    private String requestedModel;

    @Column(length = 100)
    private String resolvedProvider;

    @Column(length = 100)
    private String resolvedModel;

    @Column(nullable = false, length = 60)
    private String status = "in_progress";

    @Column(nullable = false)
    private int promptTokens;

    @Column(nullable = false)
    private int completionTokens;

    @Column(nullable = false, precision = 18, scale = 10)
    private BigDecimal costUsd = BigDecimal.ZERO;

    @Column(nullable = false, length = 10)
    private String cacheResult = "miss";

    @Column(nullable = false)
    private boolean fallbackUsed;

    private String routeReason;

    @Column(nullable = false)
    private int retries;

    @Column(nullable = false)
    private long latencyMs;

    @Column(nullable = false)
    private Instant createdAt;

    protected RequestLog() {
    }

    public RequestLog(String requestId, String virtualKey, String requestedModel, Instant createdAt) {
        this.requestId = requestId;
        this.virtualKey = virtualKey;
        this.requestedModel = requestedModel;
        this.createdAt = createdAt;
    }

    public void routedTo(String provider, String model, String reason) {
        this.resolvedProvider = provider;
        this.resolvedModel = model;
        this.routeReason = reason;
    }

    public void completed(int promptTokens, int completionTokens, BigDecimal costUsd, boolean fallbackUsed,
                          int retries, long latencyMs) {
        this.status = "ok";
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.costUsd = costUsd;
        this.fallbackUsed = fallbackUsed;
        this.retries = retries;
        this.latencyMs = latencyMs;
    }

    public void servedFromCache(String reason, long latencyMs) {
        this.status = "cache_hit";
        this.cacheResult = "hit";
        this.routeReason = reason;
        this.latencyMs = latencyMs;
    }

    public void failed(String status, long latencyMs) {
        this.status = status;
        this.latencyMs = latencyMs;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getVirtualKey() {
        return virtualKey;
    }

    public String getRequestedModel() {
        return requestedModel;
    }

    public String getResolvedProvider() {
        return resolvedProvider;
    }

    public String getResolvedModel() {
        return resolvedModel;
    }

    public String getStatus() {
        return status;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public BigDecimal getCostUsd() {
        return costUsd;
    }

    public String getCacheResult() {
        return cacheResult;
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    public String getRouteReason() {
        return routeReason;
    }

    public int getRetries() {
        return retries;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
