package com.prismai.gateway.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="semantic_cache_entries", indexes=@Index(name="idx_cache_scope",columnList="virtualKey,modelAlias"))
public class CacheEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String virtualKey;
    @Column(nullable=false) private String modelAlias;
    @Column(nullable=false,length=4000) private String normalizedPrompt;
    @Column(nullable=false,columnDefinition="text") private String responseJson;
    @Column(nullable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private long hitCount;
    protected CacheEntry(){}
    public CacheEntry(String key,String alias,String prompt,String response){virtualKey=key;modelAlias=alias;normalizedPrompt=prompt;responseJson=response;}
    public String getVirtualKey(){return virtualKey;} public String getModelAlias(){return modelAlias;}
    public String getNormalizedPrompt(){return normalizedPrompt;} public String getResponseJson(){return responseJson;}
    public void incrementHit(){hitCount++;} public long getHitCount(){return hitCount;}
    public Instant getCreatedAt(){return createdAt;}
}
