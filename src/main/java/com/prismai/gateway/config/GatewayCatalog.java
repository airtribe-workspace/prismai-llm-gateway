package com.prismai.gateway.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.config.GatewayDefinition.Alias;
import com.prismai.gateway.config.GatewayDefinition.Provider;
import com.prismai.gateway.config.GatewayDefinition.Retry;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class GatewayCatalog {
    private static final Retry DEFAULT_RETRY = new Retry(3, 200, 2);

    private final List<Provider> providers;
    private final Map<String, Alias> aliases;
    private final Map<String, ModelPrice> prices;
    private final Retry retry;

    public GatewayCatalog(ObjectMapper mapper, PrismProperties properties, Environment environment) throws IOException {
        GatewayDefinition definition = mapper.readValue(Path.of(properties.configFile()).toFile(), GatewayDefinition.class);
        this.providers = definition.providers().stream()
                .map(provider -> new Provider(provider.name(),
                        environment.resolvePlaceholders(provider.baseUrl()),
                        environment.resolvePlaceholders(provider.apiKey())))
                .toList();
        this.aliases = Map.copyOf(definition.modelAliases());
        this.prices = mapper.readValue(Path.of(properties.pricingFile()).toFile(), new TypeReference<>() {});
        this.retry = definition.retry() == null ? DEFAULT_RETRY : definition.retry();
        validate();
    }

    public Retry retry() {
        return retry;
    }

    public List<String> modelsFor(String alias) {
        Alias definition = aliases.get(alias);
        if (definition == null || definition.primary() == null) {
            return List.of();
        }
        List<String> models = new ArrayList<>();
        models.add(definition.primary());
        if (definition.fallbacks() != null) {
            models.addAll(definition.fallbacks());
        }
        return List.copyOf(models);
    }

    public Map<String, String> difficultyRoutes(String alias) {
        Alias definition = aliases.get(alias);
        return definition == null || definition.routeByDifficulty() == null ? Map.of() : definition.routeByDifficulty();
    }

    public Provider providerFor(String model) {
        return findProvider(model)
                .orElseThrow(() -> new IllegalStateException("No provider configured for model " + model));
    }

    public ModelPrice priceOf(String model) {
        ModelPrice price = prices.get(model);
        if (price == null) {
            throw new IllegalStateException("No pricing configured for model " + model);
        }
        return price;
    }

    private Optional<Provider> findProvider(String model) {
        return providers.stream().filter(provider -> model.startsWith(provider.name() + "-")).findFirst();
    }

    private void validate() {
        if (retry.maxAttempts() < 1 || retry.initialBackoffMs() < 0 || retry.backoffMultiplier() < 1) {
            throw new IllegalStateException("Gateway retry settings are invalid");
        }
        aliases.keySet().forEach(alias -> {
            modelsFor(alias).forEach(model -> {
                providerFor(model);
                priceOf(model);
            });
            difficultyRoutes(alias).values().forEach(target -> {
                if (modelsFor(target).isEmpty()) {
                    throw new IllegalStateException("Alias " + alias + " routes to unknown alias " + target);
                }
            });
        });
    }
}
