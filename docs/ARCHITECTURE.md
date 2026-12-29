# Architecture

## Request path

1. Caller sends an OpenAI-compatible chat completion request and a virtual key.
2. Authentication resolves the tenant. The gateway checks alias allowlist, request rate and current monthly spend.
3. `auto` requests use `PromptClassifier`; explicit aliases bypass classification.
4. `SemanticCacheService` searches entries scoped by both virtual key and alias.
5. On miss, `ChatGatewayService` resolves the ordered model chain and calls the `ProviderAdapter`.
6. Provider usage drives cost calculation. Monthly usage and a request log are persisted.
7. Response includes Prism headers; the console reads usage, logs and cache statistics.

## Component boundaries

- `ProviderAdapter`: isolates OpenAI-compatible upstream providers.
- `GatewayConfig`: loads provider registry, aliases, fallbacks and pricing.
- `PromptClassifier`: replaceable routing decision component.
- `SemanticCacheService`: replaceable matching component. Current substitute uses normalized token overlap.
- `RateLimitService`: Redis Lua script for atomic fixed-window RPM admission.
- `UsageService`: persists monthly token and cost aggregates.
- `RequestLog`: one trace record per data-plane request.

## Data stores

PostgreSQL stores tenant keys, request logs, monthly aggregates and cached responses. Redis stores the atomic per-minute request counters. Docker Compose starts all infrastructure and two mock providers.

## Concurrency policy

RPM admission is atomic at Redis level. Monthly usage is aggregated in PostgreSQL. The current sample does a budget pre-check followed by post-call accounting; simultaneous requests can race at the budget boundary. This is a known gap and must be addressed with a database-backed reservation/settlement ledger before claiming strict budget admission under concurrency.
