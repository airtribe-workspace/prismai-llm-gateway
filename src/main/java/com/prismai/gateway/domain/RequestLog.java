package com.prismai.gateway.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "request_logs", indexes = {
        @Index(name="idx_logs_key_created", columnList="virtualKey,createdAt"),
        @Index(name="idx_logs_created", columnList="createdAt")
})
public class RequestLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false) private String requestId;
    @Column(nullable=false) private String virtualKey;
    @Column(nullable=false) private String requestedModel;
    private String resolvedProvider;
    private String resolvedModel;
    @Column(nullable=false) private String status;
    private int promptTokens;
    private int completionTokens;
    @Column(precision=18, scale=10, nullable=false) private BigDecimal costUsd = BigDecimal.ZERO;
    @Column(nullable=false) private String cacheResult = "miss";
    @Column(nullable=false) private boolean fallbackUsed;
    private String routeReason;
    private int retries;
    private long latencyMs;
    @Column(nullable=false) private Instant createdAt = Instant.now();

    protected RequestLog() {}
    public RequestLog(String requestId, String virtualKey, String requestedModel) {
        this.requestId=requestId; this.virtualKey=virtualKey; this.requestedModel=requestedModel;
    }
    public void complete(String provider, String model, String status, int promptTokens, int completionTokens,
                         BigDecimal cost, String cache, boolean fallback, String reason, int retries, long latency) {
        this.resolvedProvider=provider; this.resolvedModel=model; this.status=status;
        this.promptTokens=promptTokens; this.completionTokens=completionTokens; this.costUsd=cost;
        this.cacheResult=cache; this.fallbackUsed=fallback; this.routeReason=reason;
        this.retries=retries; this.latencyMs=latency;
    }
    public void reject(String status, long latency) { this.status=status; this.latencyMs=latency; }
    public String getRequestId(){return requestId;} public String getVirtualKey(){return virtualKey;}
    public String getRequestedModel(){return requestedModel;} public String getResolvedProvider(){return resolvedProvider;}
    public String getResolvedModel(){return resolvedModel;} public String getStatus(){return status;}
    public int getPromptTokens(){return promptTokens;} public int getCompletionTokens(){return completionTokens;}
    public BigDecimal getCostUsd(){return costUsd;} public String getCacheResult(){return cacheResult;}
    public boolean isFallbackUsed(){return fallbackUsed;} public String getRouteReason(){return routeReason;}
    public int getRetries(){return retries;} public long getLatencyMs(){return latencyMs;} public Instant getCreatedAt(){return createdAt;}
}
