# Implementation status and known gaps

This archive provides the application structure and a substantial working baseline. It must not be represented as fully satisfying every assessment item until the verification commands pass and the gaps below are closed.

## Implemented in this baseline

- Java 21 / Spring Boot Maven project.
- Loads the original seed keys, provider aliases, and model prices.
- OpenAI-shaped non-streaming completion endpoint.
- Provider adapter abstraction and two mock provider processes.
- Alias chain configuration, retries and ordered failover for non-streaming requests.
- `auto` prompt classifier using task semantics rather than length alone.
- Tenant-scoped persistent cache with normalized token overlap.
- Cost formula based on provider-reported token usage.
- PostgreSQL request logs and monthly usage aggregates.
- Redis atomic fixed-window RPM limiter.
- Basic streaming pass-through endpoint with SSE terminator.
- Usage, logs and cache-stat admin endpoints; simple console.
- Smoke/load/routing evaluation scripts and unit tests.

## Gaps to resolve before final submission

1. **Budget concurrency:** current check-then-record can overshoot when multiple requests are admitted simultaneously. Implement an atomic reservation/settlement ledger (e.g. locked tenant-month row or conditional SQL update) and prove zero overspend under a concurrent budget test.
2. **TPM enforcement:** seed token limits are loaded but a token-per-minute limiter is not yet enforced.
3. **Streaming accounting/failover:** streaming currently selects the primary provider and records usage only when usage appears in the final SSE chunk. Add fallback before response headers, parse provider SSE robustly, and persist a failure log when a stream terminates abnormally.
4. **Cache semantics:** the current token-set similarity is a documented local substitute, not a vector embedding model. Evaluate both paraphrase pairs and the near-miss; tune or replace with embeddings if it misses.
5. **Cache safety:** add TTL/eviction and avoid caching time-sensitive or non-deterministic prompts.
6. **Streaming protocol:** validate whether the upstream emits complete SSE frames or arbitrary network fragments; use a frame parser to preserve boundaries.
7. **Routing eval:** improve the classifier until it beats the length-only baseline and report actual accuracy from `scripts/routing_eval.py`.
8. **Testing:** add integration tests for allowlists, RPM concurrency, budgets, tenant cache isolation, fallback and streaming. Run the smoke/load scripts and attach real outputs.
9. **Admin security:** protect console/admin routes with a strong secret and add CORS/auth policy appropriate to the deployment.
10. **Operational readiness:** add migrations (Flyway), structured logs, metrics, tracing, circuit breaker and provider health management.

## Do not claim

- Do not claim zero budget over-admission.
- Do not claim 100% smoke/load test success without executing the scripts.
- Do not claim embedding-grade semantic cache quality without measuring the paraphrase and near-miss cases.
- Do not claim fully buffered-proof streaming until the progressive arrival test is observed.
