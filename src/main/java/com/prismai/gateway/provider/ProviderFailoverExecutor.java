package com.prismai.gateway.provider;

import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.config.GatewayDefinition.Retry;
import com.prismai.gateway.exception.PrismException;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;

@Component
public class ProviderFailoverExecutor {
    private static final Logger log = LoggerFactory.getLogger(ProviderFailoverExecutor.class);

    private final ProviderAdapter provider;
    private final GatewayCatalog catalog;

    public ProviderFailoverExecutor(ProviderAdapter provider, GatewayCatalog catalog) {
        this.provider = provider;
        this.catalog = catalog;
    }

    public Execution execute(List<String> models, ChatCompletionRequest request) {
        Retry retry = catalog.retry();
        int failures = 0;
        for (int position = 0; position < models.size(); position++) {
            String model = models.get(position);
            double backoffMs = retry.initialBackoffMs();
            for (int attempt = 1; attempt <= retry.maxAttempts(); attempt++) {
                try {
                    return new Execution(provider.complete(model, request), position > 0, failures);
                } catch (RuntimeException ex) {
                    failures++;
                    log.warn("Provider call failed: model={} attempt={} cause={}", model, attempt, describe(ex));
                    if (attempt == retry.maxAttempts() || !isRetryable(ex)) {
                        break;
                    }
                    pause((long) backoffMs);
                    backoffMs *= retry.backoffMultiplier();
                }
            }
        }
        throw new PrismException(HttpStatus.BAD_GATEWAY, "upstream_error", "All configured providers failed");
    }

    private boolean isRetryable(RuntimeException ex) {
        if (ex instanceof WebClientResponseException response) {
            HttpStatusCode status = response.getStatusCode();
            return !status.is4xxClientError()
                    || status.value() == HttpStatus.REQUEST_TIMEOUT.value()
                    || status.value() == HttpStatus.TOO_MANY_REQUESTS.value();
        }
        return true;
    }

    private String describe(RuntimeException ex) {
        if (ex instanceof WebClientResponseException response) {
            return "HTTP " + response.getStatusCode().value();
        }
        return (ex.getCause() == null ? ex : ex.getCause()).getClass().getSimpleName();
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PrismException(HttpStatus.SERVICE_UNAVAILABLE, "service_unavailable", "Request was interrupted");
        }
    }

    public record Execution(ProviderResult result, boolean fallbackUsed, int failures) {}
}
