# Architecture

## Request path

1. `CorrelationIdFilter` assigns a correlation ID, which is also stored as the request ID in `request_logs`.
2. `AuthenticationService` resolves the tenant from the virtual key.
3. `ChatGatewayService` checks the alias allowlist, resolves a route, applies the request rate limit and checks monthly spend.
4. `RoutingService` maps an alias to an ordered model chain. The `auto` alias is resolved through `PromptClassifier`.
5. `SemanticCacheService` looks for a similar earlier prompt from the same tenant and tier.
6. On a miss, `ProviderFailoverExecutor` calls each model in the chain with retries and exponential backoff.
7. Provider-reported tokens drive the cost. Usage and the request log are persisted, and gateway headers are returned.

Streaming requests follow steps 1 to 4, then relay provider events to the client as they arrive. They do not use the cache or fallback.

## Components

| Component                  | Responsibility                                                     |
|----------------------------|--------------------------------------------------------------------|
| `GatewayCatalog`           | Loads and validates providers, aliases, retry settings and pricing |
| `RoutingService`           | Alias and difficulty routing                                       |
| `PromptClassifier`         | Keyword-based difficulty decision                                  |
| `RateLimitService`         | Atomic fixed-window request limit in Redis                         |
| `UsageService`             | Budget check and monthly aggregates                                |
| `SemanticCacheService`     | Tenant-scoped response cache based on token overlap                |
| `ProviderAdapter`          | Boundary to OpenAI-compatible providers                            |
| `ProviderFailoverExecutor` | Retry and ordered fallback                                         |
| `ChatStreamWriter`         | Server-sent event relay and stream accounting                      |
| `AdminTokenInterceptor`    | Protects `/admin/**`                                               |

## Data stores

| Store      | Contents                                                                                                 |
|------------|----------------------------------------------------------------------------------------------------------|
| PostgreSQL | `virtual_keys`, `virtual_key_allowed_models`, `monthly_usage`, `request_logs`, `semantic_cache_entries`   |
| Redis      | Per-minute request counters, `prism:rpm:<key>:<minute>`                                                  |

The schema is defined in `src/main/resources/schema.sql`. Hibernate only validates it.

## Concurrency and failure behaviour

- Rate-limit admission is a single Redis script, so concurrent requests cannot exceed the limit within a window.
- Monthly usage is updated with an atomic SQL increment, so concurrent updates are not lost.
- The budget check runs before the provider call and accounting runs after it. Simultaneous requests can therefore overshoot a budget.
- Client errors from a provider are not retried on the same model, except 408 and 429.
- When PostgreSQL or Redis is unavailable, requests are refused with `503`.
