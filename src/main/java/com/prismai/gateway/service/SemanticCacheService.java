package com.prismai.gateway.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.domain.CacheEntry;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.CacheEntryRepository;
import com.prismai.gateway.web.dto.CacheStats;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.Clock;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.LongAdder;
import java.util.regex.Pattern;

@Service
public class SemanticCacheService {
    private static final Logger log = LoggerFactory.getLogger(SemanticCacheService.class);
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}@._]+");
    private static final Set<String> STOP_WORDS = Set.of("the", "a", "an", "is", "are", "to", "of", "on", "in", "for",
            "how", "what", "do", "i", "my", "can", "if", "me");

    private final CacheEntryRepository entries;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final LongAdder hits = new LongAdder();
    private final LongAdder misses = new LongAdder();

    public SemanticCacheService(CacheEntryRepository entries, ObjectMapper mapper, Clock clock) {
        this.entries = entries;
        this.mapper = mapper;
        this.clock = clock;
    }

    public Optional<JsonNode> find(TenantKey tenant, String tier, ChatCompletionRequest request) {
        if (!isCacheable(tenant, request)) {
            return Optional.empty();
        }
        Set<String> query = tokens(request.lastUserPrompt());
        for (CacheEntry entry : entries.findByVirtualKeyAndModelAlias(tenant.getVirtualKey(), tier)) {
            if (similarity(query, tokens(entry.getNormalizedPrompt())) >= tenant.getSimilarityThreshold()) {
                JsonNode response = parse(entry);
                entries.incrementHits(entry.getId());
                hits.increment();
                return Optional.of(response);
            }
        }
        misses.increment();
        return Optional.empty();
    }

    public void store(TenantKey tenant, String tier, ChatCompletionRequest request, JsonNode response) {
        if (!isCacheable(tenant, request)) {
            return;
        }
        String prompt = String.join(" ", tokens(request.lastUserPrompt()));
        if (prompt.isEmpty() || prompt.length() > CacheEntry.MAX_PROMPT_LENGTH) {
            return;
        }
        try {
            entries.save(new CacheEntry(tenant.getVirtualKey(), tier, prompt, response.toString(), clock.instant()));
        } catch (DataAccessException ex) {
            log.warn("Response could not be cached", ex);
        }
    }

    public CacheStats stats() {
        return CacheStats.of(hits.sum(), misses.sum());
    }

    private boolean isCacheable(TenantKey tenant, ChatCompletionRequest request) {
        return tenant.isCacheEnabled() && request.messages().size() == 1;
    }

    private JsonNode parse(CacheEntry entry) {
        try {
            return mapper.readTree(entry.getResponseJson());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cache entry " + entry.getId() + " is not valid JSON", ex);
        }
    }

    private Set<String> tokens(String text) {
        String normalized = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFKC);
        Set<String> tokens = new LinkedHashSet<>();
        for (String token : SEPARATORS.split(normalized)) {
            if (!token.isEmpty() && !STOP_WORDS.contains(token)) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private double similarity(Set<String> left, Set<String> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return 0;
        }
        Set<String> intersection = new HashSet<>(left);
        intersection.retainAll(right);
        return (double) intersection.size() / (left.size() + right.size() - intersection.size());
    }
}
