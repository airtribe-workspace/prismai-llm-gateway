package com.prismai.gateway.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.TenantKeyRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class SeedDataLoader implements CommandLineRunner {
    private final ObjectMapper mapper; private final PrismProperties properties; private final TenantKeyRepository repository;
    public SeedDataLoader(ObjectMapper mapper,PrismProperties properties,TenantKeyRepository repository){
        this.mapper=mapper;this.properties=properties;this.repository=repository;
    }
    @Override public void run(String... args) throws Exception {
        JsonNode tenants=mapper.readTree(Files.readString(Path.of(properties.seedFile()))).path("tenants");
        for(JsonNode t:tenants){
            String key=t.path("virtual_key").asText();
            if(repository.existsByVirtualKey(key)) continue;
            List<String> allowed=new ArrayList<>(); t.path("model_allowlist").forEach(n->allowed.add(n.asText()));
            JsonNode cache=t.path("semantic_cache"), limit=t.path("rate_limit");
            repository.save(new TenantKey(key,t.path("team").asText(),
                    t.path("monthly_budget_usd").decimalValue(),limit.path("requests_per_minute").asInt(),
                    limit.path("tokens_per_minute").asInt(),cache.path("enabled").asBoolean(),
                    cache.path("similarity_threshold").asDouble(0.90),allowed));
        }
    }
}
