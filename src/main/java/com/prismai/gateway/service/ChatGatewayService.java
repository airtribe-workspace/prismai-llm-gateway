package com.prismai.gateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.prismai.gateway.config.GatewayCatalog;
import com.prismai.gateway.domain.RequestLog;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.exception.PrismException;
import com.prismai.gateway.provider.ProviderAdapter;
import com.prismai.gateway.provider.ProviderFailoverExecutor;
import com.prismai.gateway.provider.ProviderFailoverExecutor.Execution;
import com.prismai.gateway.provider.ProviderResult;
import com.prismai.gateway.repository.RequestLogRepository;
import com.prismai.gateway.service.RoutingService.Route;
import com.prismai.gateway.web.dto.ChatCompletionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class ChatGatewayService {
    private final RateLimitService rateLimits;
    private final UsageService usage;
    private final RoutingService routing;
    private final SemanticCacheService cache;
    private final ProviderFailoverExecutor failover;
    private final ProviderAdapter provider;
    private final GatewayCatalog catalog;
    private final CostCalculator costs;
    private final RequestLogRepository logs;
    private final Clock clock;

    public ChatGatewayService(RateLimitService rateLimits, UsageService usage, RoutingService routing,
                              SemanticCacheService cache, ProviderFailoverExecutor failover, ProviderAdapter provider,
                              GatewayCatalog catalog, CostCalculator costs, RequestLogRepository logs, Clock clock) {
        this.rateLimits = rateLimits;
        this.usage = usage;
        this.routing = routing;
        this.cache = cache;
        this.failover = failover;
        this.provider = provider;
        this.catalog = catalog;
        this.costs = costs;
        this.logs = logs;
        this.clock = clock;
    }

    public ChatReply complete(TenantKey tenant, ChatCompletionRequest request, String requestId) {
        long startedAt = System.nanoTime();
        RequestLog entry = open(tenant, request, requestId);
        return recordingFailures(entry, startedAt, () -> {
            Route route = admit(tenant, request);
            Optional<JsonNode> cached = cache.find(tenant, route.tier(), request);
            return cached.isPresent()
                    ? replyFromCache(tenant, route, entry, startedAt, cached.get())
                    : replyFromProvider(tenant, request, route, entry, startedAt);
        });
    }

    public ChatStream stream(TenantKey tenant, ChatCompletionRequest request, String requestId) {
        long startedAt = System.nanoTime();
        RequestLog entry = open(tenant, request, requestId);
        return recordingFailures(entry, startedAt, () -> {
            Route route = admit(tenant, request);
            String model = route.models().getFirst();
            String providerName = catalog.providerFor(model).name();
            entry.routedTo(providerName, model, route.reason());
            return new ChatStream(provider.stream(model, request), providerName + "/" + model, model, entry, startedAt);
        });
    }

    public void completeStream(ChatStream stream, int promptTokens, int completionTokens) {
        BigDecimal cost = costs.calculate(stream.model(), promptTokens, completionTokens);
        usage.recordCompletion(stream.entry().getVirtualKey(), promptTokens, completionTokens, cost);
        stream.entry().completed(promptTokens, completionTokens, cost, false, 0, elapsedMs(stream.startedAt()));
        logs.save(stream.entry());
    }

    public void failStream(ChatStream stream) {
        stream.entry().failed("stream_error", elapsedMs(stream.startedAt()));
        logs.save(stream.entry());
    }

    private RequestLog open(TenantKey tenant, ChatCompletionRequest request, String requestId) {
        return logs.save(new RequestLog(requestId, tenant.getVirtualKey(), request.model(), clock.instant()));
    }

    private Route admit(TenantKey tenant, ChatCompletionRequest request) {
        if (!tenant.allows(request.model())) {
            throw new PrismException(HttpStatus.FORBIDDEN, "model_not_allowed",
                    "Model alias is not allowed for this virtual key");
        }
        Route route = routing.resolve(request);
        rateLimits.admit(tenant);
        usage.checkBudget(tenant);
        return route;
    }

    private ChatReply replyFromCache(TenantKey tenant, Route route, RequestLog entry, long startedAt, JsonNode body) {
        usage.recordCacheHit(tenant.getVirtualKey());
        entry.servedFromCache(route.reason(), elapsedMs(startedAt));
        logs.save(entry);
        return new ChatReply(body, "cache", true, false, BigDecimal.ZERO);
    }

    private ChatReply replyFromProvider(TenantKey tenant, ChatCompletionRequest request, Route route,
                                        RequestLog entry, long startedAt) {
        Execution execution = failover.execute(route.models(), request);
        ProviderResult result = execution.result();
        BigDecimal cost = costs.calculate(result.model(), result.promptTokens(), result.completionTokens());
        usage.recordCompletion(tenant.getVirtualKey(), result.promptTokens(), result.completionTokens(), cost);
        cache.store(tenant, route.tier(), request, result.response());
        entry.routedTo(result.provider(), result.model(), route.reason());
        entry.completed(result.promptTokens(), result.completionTokens(), cost, execution.fallbackUsed(),
                execution.failures(), elapsedMs(startedAt));
        logs.save(entry);
        return new ChatReply(result.response(), result.provider() + "/" + result.model(), false,
                execution.fallbackUsed(), cost);
    }

    private <T> T recordingFailures(RequestLog entry, long startedAt, Supplier<T> action) {
        try {
            return action.get();
        } catch (PrismException ex) {
            String status = ex.status().is5xxServerError() ? ex.code() : "rejected_" + ex.code();
            entry.failed(status, elapsedMs(startedAt));
            logs.save(entry);
            throw ex;
        } catch (RuntimeException ex) {
            entry.failed("internal_error", elapsedMs(startedAt));
            logs.save(entry);
            throw ex;
        }
    }

    private long elapsedMs(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }

    public record ChatReply(JsonNode body, String provider, boolean cacheHit, boolean fallbackUsed, BigDecimal cost) {}

    public record ChatStream(Flux<String> frames, String provider, String model, RequestLog entry, long startedAt) {}
}
