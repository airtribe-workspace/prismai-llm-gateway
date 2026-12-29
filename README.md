# PrismAI – Intelligent LLM Gateway

A Java 21 / Spring Boot implementation of Prism capstone: an OpenAI-compatible, multi-tenant LLM gateway with alias routing, semantic response caching, provider adapters, streaming, usage metering and an operations console.

> **Important implementation note:** This repository is a functional capstone starter, not a certified production gateway. Read `docs/IMPLEMENTATION_STATUS.md` before relying on features such as distributed budget reservations, streaming failover, token-per-minute enforcement, and semantic similarity quality. The included scripts should be run against the completed environment and the verification report updated with real output.

## Stack

- Java 21, Spring Boot 3.4, Spring MVC + WebClient
- PostgreSQL for virtual keys, request logs, monthly usage and cache entries
- Redis atomic `INCR`/`EXPIRE` limiter for requests per minute
- Two OpenAI-compatible Python mock providers
- Static HTML operations console

## Quick start

Prerequisites: Java 21, Maven 3.9+, Docker Compose, Python 3.9+.

```bash
docker compose up -d postgres redis alpha beta
mvn spring-boot:run
```

Gateway: `http://localhost:8080`  
Ops console: open `frontend/index.html` in a browser.  
Health: `http://localhost:8080/actuator/health`

The app loads `data/model_pricing.json`, `data/seed_keys.json`, and `data/gateway_config.sample.json` at startup. Original keys and aliases are preserved.

## keys

| Team | Virtual key | Allowed aliases | RPM | Monthly budget |
|---|---|---|---:|---:|
| search | `prism-sk-search-1a2b3c` | fast | 60 | $50 |
| research | `prism-sk-research-4d5e6f` | fast, smart, auto | 300 | $500 |
| free-tier | `prism-sk-free-7g8h9i` | fast | 10 | $5 |
| budget-demo | `prism-sk-budget-demo-0j1k2l` | fast | 60 | $0.00001 |

## Chat API

`POST /v1/chat/completions`

```bash
curl -i http://localhost:8080/v1/chat/completions \
  -H 'Authorization: Bearer prism-sk-search-1a2b3c' \
  -H 'Content-Type: application/json' \
  -d '{"model":"fast","messages":[{"role":"user","content":"What is a message queue?"}]}'
```

Required response headers:
- `x-prism-provider`
- `x-prism-cache` (`hit` or `miss`)
- `x-prism-fallback` (`true` or `false`)
- `x-prism-cost-usd` on non-streaming responses

Streaming request: add `"stream": true`; response uses Server-Sent Events and ends with `data: [DONE]`.

## Admin APIs

All admin endpoints require `X-Prism-Admin-Token: prism-admin-demo` (override with `PRISM_ADMIN_TOKEN`).

- `GET /admin/usage?key=<virtual-key>`
- `GET /admin/logs?key=<optional-key>&limit=50`
- `GET /admin/cache/stats`

## Provider failure injection

```bash
curl -X POST http://localhost:9001/admin/config -H 'Content-Type: application/json' -d '{"mode":"down"}'
# restore
curl -X POST http://localhost:9001/admin/config -H 'Content-Type: application/json' -d '{"mode":"ok","fail_rate":0,"latency_ms":0}'
```

The configured fallback chain is alpha → beta for each tier.

## Verification commands

```bash
python3 scripts/routing_eval.py
python3 scripts/smoke_test.py --url http://localhost:8080 --key prism-sk-search-1a2b3c --model fast
python3 scripts/load_test.py --url http://localhost:8080 --key prism-sk-free-7g8h9i --model fast --requests 30 --concurrency 10 --rpm-limit 10
mvn test
```

Do not report passing results until these commands have been executed successfully. Record actual output in `docs/VERIFICATION_REPORT_TEMPLATE.md`.

## Project layout

```text
src/main/java/com/prismai/gateway/
  api/          REST controllers, DTOs and error mapping
  config/       external configuration and seed loading
  domain/       JPA entities
  provider/     provider adapter abstraction and OpenAI-compatible adapter
  repository/   persistence repositories
  service/      auth, routing, rate limiting, cache, cost and usage services
data/           canonical pricing, keys, gateway config and routing eval data
scripts/        mock provider, smoke test, load test and routing evaluator
frontend/       lightweight ops console
docs/           architecture, implementation status and verification notes
```

## Security notes

- Client calls authenticate with virtual keys; provider keys remain in server-side config.
- Do not commit real provider credentials. Use environment variables or a secret manager for real deployments.
- Admin endpoints use a separate demo token; replace it and add network-level protection before deployment.
- Prompt/response payloads are not persisted in request logs. Cache responses are persisted, so apply retention and encryption policies in production.

## License / attribution

Prepared as an independent implementation for the Prism capstone.
