package com.prismai.gateway.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CacheStats(long hits, long misses, @JsonProperty("hit_rate") double hitRate) {
    public static CacheStats of(long hits, long misses) {
        long total = hits + misses;
        return new CacheStats(hits, misses, total == 0 ? 0 : (double) hits / total);
    }
}
