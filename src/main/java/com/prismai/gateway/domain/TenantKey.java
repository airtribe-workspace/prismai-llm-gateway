package com.prismai.gateway.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "virtual_keys")
public class TenantKey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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
    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "virtual_key_allowed_models", joinColumns = @JoinColumn(name = "virtual_key_id"))
    @Column(name = "model_alias", nullable = false, length = 100)
    private Set<String> modelAllowlist = new HashSet<>();

    protected TenantKey() {
    }

    public TenantKey(String virtualKey, String team, BigDecimal monthlyBudgetUsd, int requestsPerMinute,
                     int tokensPerMinute, boolean cacheEnabled, double similarityThreshold,
                     List<String> modelAllowlist, Instant createdAt) {
        this.virtualKey = virtualKey;
        this.team = team;
        this.monthlyBudgetUsd = monthlyBudgetUsd;
        this.requestsPerMinute = requestsPerMinute;
        this.tokensPerMinute = tokensPerMinute;
        this.cacheEnabled = cacheEnabled;
        this.similarityThreshold = similarityThreshold;
        this.modelAllowlist = new HashSet<>(modelAllowlist);
        this.createdAt = createdAt;
    }

    public String getVirtualKey() {
        return virtualKey;
    }

    public String getTeam() {
        return team;
    }

    public BigDecimal getMonthlyBudgetUsd() {
        return monthlyBudgetUsd;
    }

    public int getRequestsPerMinute() {
        return requestsPerMinute;
    }

    public boolean isCacheEnabled() {
        return cacheEnabled;
    }

    public double getSimilarityThreshold() {
        return similarityThreshold;
    }

    public boolean allows(String modelAlias) {
        return modelAllowlist.contains(modelAlias);
    }
}
