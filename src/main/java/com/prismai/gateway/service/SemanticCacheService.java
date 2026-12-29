package com.prismai.gateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.domain.CacheEntry;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.CacheEntryRepository;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Tenant-scoped semantic cache using normalized token-set cosine/Jaccard-like
 * similarity. This dependency-free substitute is intentionally documented;
 * production deployments should replace it with embedding vectors.
 */
@Service
public class SemanticCacheService {
    private final CacheEntryRepository repository;
    private final ObjectMapper mapper;
    private long hits,misses;
    private static final Pattern NON_WORD=Pattern.compile("[^a-z0-9@._]+");
    private static final Set<String> STOP=Set.of("the","a","an","is","are","to","of","on","in","for","how","what","do","i","my","can","if","me");
    public SemanticCacheService(CacheEntryRepository repository,ObjectMapper mapper){this.repository=repository;this.mapper=mapper;}
    public Optional<String> find(TenantKey tenant,String alias,String prompt){
        if(!tenant.isCacheEnabled()) return Optional.empty();
        Set<String> query=tokens(prompt);
        for(CacheEntry entry:repository.findByVirtualKeyAndModelAlias(tenant.getVirtualKey(),alias)){
            double score=similarity(query,tokens(entry.getNormalizedPrompt()));
            if(score>=tenant.getSimilarityThreshold()){
                entry.incrementHit(); repository.save(entry); hits++;
                return Optional.of(entry.getResponseJson());
            }
        }
        misses++; return Optional.empty();
    }
    public void store(TenantKey tenant,String alias,String prompt,Object response){
        if(!tenant.isCacheEnabled()) return;
        try { repository.save(new CacheEntry(tenant.getVirtualKey(),alias,normalize(prompt),mapper.writeValueAsString(response))); }
        catch(Exception e){ throw new IllegalStateException("Unable to serialize cache response",e); }
    }
    private String normalize(String s){return String.join(" ",tokens(s));}
    private Set<String> tokens(String s){
        String clean=Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFKC);
        Set<String> result=new HashSet<>();
        for(String token:NON_WORD.split(clean)) if(token.length()>1&&!STOP.contains(token)) result.add(token);
        return result;
    }
    private double similarity(Set<String>a,Set<String>b){
        if(a.isEmpty()||b.isEmpty()) return 0;
        Set<String> intersection=new HashSet<>(a);intersection.retainAll(b);
        Set<String> union=new HashSet<>(a);union.addAll(b);
        return (double)intersection.size()/union.size();
    }
    public Map<String,Object> stats(){long total=hits+misses;return Map.of("hits",hits,"misses",misses,"hit_rate",total==0?0.0:(double)hits/total);}
}
