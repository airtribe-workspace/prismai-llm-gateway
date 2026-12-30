package com.prismai.gateway.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "semantic_cache_entries")
public class CacheEntry {
    public static final int MAX_PROMPT_LENGTH = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String virtualKey;

    @Column(nullable = false, length = 100)
    private String modelAlias;

    @Column(nullable = false, length = MAX_PROMPT_LENGTH)
    private String normalizedPrompt;

    @Column(nullable = false, columnDefinition = "text")
    private String responseJson;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private long hitCount;

    protected CacheEntry() {
    }

    public CacheEntry(String virtualKey, String modelAlias, String normalizedPrompt, String responseJson, Instant createdAt) {
        this.virtualKey = virtualKey;
        this.modelAlias = modelAlias;
        this.normalizedPrompt = normalizedPrompt;
        this.responseJson = responseJson;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getNormalizedPrompt() {
        return normalizedPrompt;
    }

    public String getResponseJson() {
        return responseJson;
    }
}
