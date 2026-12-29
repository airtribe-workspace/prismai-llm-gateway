package com.prismai.gateway.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "virtual_keys", indexes = @Index(name = "idx_virtual_key_value", columnList = "virtualKey", unique = true))
public class TenantKey {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 160)
    private String virtualKey;
    @Column(nullable = false, length = 100)
    private String team;
    @Column(nullable = false, precision = 18, scale = 8)
    private BigDecimal monthlyBudgetUsd;
    @Column(nullable = false)
    private int requestsPerMinute;
    @Column(nullable = false)
    private int tokensPerMinute;
    @Column(nullable = false)
    private boolean cacheEnabled;
    @Column(nullable = false)
    private double similarityThreshold;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "virtual_key_allowed_models", joinColumns = @JoinColumn(name = "virtual_key_id"))
    @Column(name = "model_alias")
    private List<String> modelAllowlist;

    protected TenantKey() {}
    public TenantKey(String virtualKey, String team, BigDecimal budget, int rpm, int tpm,
                     boolean cacheEnabled, double threshold, List<String> allowlist) {
        this.virtualKey = virtualKey; this.team = team; this.monthlyBudgetUsd = budget;
        this.requestsPerMinute = rpm; this.tokensPerMinute = tpm; this.cacheEnabled = cacheEnabled;
        this.similarityThreshold = threshold; this.modelAllowlist = allowlist; this.createdAt = Instant.now();
    }
    public Long getId(){ return id; }
    public String getVirtualKey(){ return virtualKey; }
    public String getTeam(){ return team; }
    public BigDecimal getMonthlyBudgetUsd(){ return monthlyBudgetUsd; }
    public int getRequestsPerMinute(){ return requestsPerMinute; }
    public int getTokensPerMinute(){ return tokensPerMinute; }
    public boolean isCacheEnabled(){ return cacheEnabled; }
    public double getSimilarityThreshold(){ return similarityThreshold; }
    public boolean isActive(){ return active; }
    public List<String> getModelAllowlist(){ return modelAllowlist; }
    public void setActive(boolean active){ this.active = active; }
}
