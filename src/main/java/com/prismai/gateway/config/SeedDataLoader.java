package com.prismai.gateway.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.TenantKeyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(name = "prism.seed-enabled", havingValue = "true", matchIfMissing = true)
public class SeedDataLoader implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);
    private static final double DEFAULT_SIMILARITY_THRESHOLD = 0.90;

    private final ObjectMapper mapper;
    private final PrismProperties properties;
    private final TenantKeyRepository tenants;
    private final Clock clock;

    public SeedDataLoader(ObjectMapper mapper, PrismProperties properties, TenantKeyRepository tenants, Clock clock) {
        this.mapper = mapper;
        this.properties = properties;
        this.tenants = tenants;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        int created = 0;
        for (JsonNode node : mapper.readTree(Path.of(properties.seedFile()).toFile()).path("tenants")) {
            if (!tenants.existsByVirtualKey(node.path("virtual_key").asText())) {
                tenants.save(toTenant(node));
                created++;
            }
        }
        log.info("Seed data loaded, {} virtual keys created", created);
    }

    private TenantKey toTenant(JsonNode node) {
        JsonNode cache = node.path("semantic_cache");
        JsonNode limits = node.path("rate_limit");
        List<String> allowlist = new ArrayList<>();
        node.path("model_allowlist").forEach(alias -> allowlist.add(alias.asText()));
        return new TenantKey(node.path("virtual_key").asText(), node.path("team").asText(),
                node.path("monthly_budget_usd").decimalValue(),
                limits.path("requests_per_minute").asInt(), limits.path("tokens_per_minute").asInt(),
                cache.path("enabled").asBoolean(),
                cache.path("similarity_threshold").asDouble(DEFAULT_SIMILARITY_THRESHOLD),
                allowlist, clock.instant());
    }
}
