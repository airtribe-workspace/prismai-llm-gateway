package com.prismai.gateway.service;

import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.exception.PrismException;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RoutingService {
    private final GatewayCatalog catalog;
    private final PromptClassifier classifier;

    public RoutingService(GatewayCatalog catalog, PromptClassifier classifier) {
        this.catalog = catalog;
        this.classifier = classifier;
    }

    public Route resolve(ChatCompletionRequest request) {
        Map<String, String> difficultyRoutes = catalog.difficultyRoutes(request.model());
        if (difficultyRoutes.isEmpty()) {
            return route(request.model(), "explicit model alias");
        }
        PromptClassifier.Decision decision = classifier.classify(request.lastUserPrompt());
        return route(difficultyRoutes.get(decision.difficulty().key()), decision.reason());
    }

    private Route route(String tier, String reason) {
        List<String> models = tier == null ? List.of() : catalog.modelsFor(tier);
        if (models.isEmpty()) {
            throw new PrismException(HttpStatus.NOT_FOUND, "not_found_error", "No route configured for the requested model");
        }
        return new Route(tier, models, reason);
    }

    public record Route(String tier, List<String> models, String reason) {}
}
