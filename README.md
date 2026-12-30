# PrismAI — Intelligent LLM Gateway

PrismAI is a multi-tenant gateway in front of OpenAI-compatible LLM providers. It provides virtual keys, alias and difficulty-based routing, response caching, provider failover, streaming, rate limits, monthly budgets, usage metering and an operations console.

## Technology

- Java 21, Spring Boot 3.5, Gradle
- PostgreSQL 16 for tenants, usage, request logs and cached responses
- Redis 7 for atomic rate limiting
- Static HTML/JavaScript operations console served by the application

## Quick start

### Requirements

- JDK 21
- Docker Compose, or PostgreSQL 16 and Redis 7 instances
- Python 3.9+ for the provider simulators and verification scripts
- Gradle is provided by the included wrapper

### Run with Docker Compose

```bash
docker compose up --build
```

Open http://127.0.0.1:8080 and sign in with the admin token `prism-admin-token`.

### Run with Gradle

1. Create the database as a PostgreSQL administrator:

   ```bash
   psql -h 127.0.0.1 -U postgres -f docs/database-setup.sql
   ```

2. Start Redis on port 6379 and the two provider simulators:

   ```bash
   docker compose up -d alpha beta
   ```

3. Start the gateway from the project root:

   ```bash
   ./gradlew bootRun
   ```

The application creates its tables from `schema.sql` at startup. Where database changes are applied manually, run `src/main/resources/schema.sql` as the `prism` user and set `DB_INIT_MODE=never`.

## Credentials

| Purpose             | Value                                    |
|---------------------|------------------------------------------|
| Database URL        | `jdbc:postgresql://127.0.0.1:5432/prism` |
| Database name       | `prism`                                  |
| Database user       | `prism`                                  |
| Database password   | `prism`                                  |
| Console / admin API | `prism-admin-token`                      |

These are initial values. Change them in any shared environment: copy `.env.example` to `.env` for Docker Compose, or set the environment variables below. PostgreSQL applies the user and password only when its volume is first created.

### Virtual keys

Created at startup from `data/seed_keys.json` when they do not exist.

| Team          | Virtual key                  | Aliases           | Requests/min | Monthly budget |
|---------------|------------------------------|-------------------|-------------:|---------------:|
| search        | `prism-sk-search-1a2b3c`     | fast              |           60 |            $50 |
| research      | `prism-sk-research-4d5e6f`   | fast, smart, auto |          300 |           $500 |
| free-tier     | `prism-sk-free-7g8h9i`       | fast              |           10 |             $5 |
| budget-capped | `prism-sk-budget-0j1k2l`     | fast              |           60 |       $0.00001 |

## Configuration

Settings live in `src/main/resources/application.properties`, can be overridden with environment variables, and are validated at startup.

| Variable              | Default                                  | Purpose                                       |
|-----------------------|------------------------------------------|-----------------------------------------------|
| `DB_URL`              | `jdbc:postgresql://127.0.0.1:5432/prism` | JDBC URL                                      |
| `DB_USERNAME`         | `prism`                                  | Database user                                 |
| `DB_PASSWORD`         | `prism`                                  | Database password                             |
| `DB_INIT_MODE`        | `always`                                 | `never` skips `schema.sql` at startup         |
| `REDIS_HOST`          | `127.0.0.1`                              | Redis host                                    |
| `REDIS_PORT`          | `6379`                                   | Redis port                                    |
| `REDIS_PASSWORD`      | empty                                    | Redis password                                |
| `PRISM_ADMIN_TOKEN`   | `prism-admin-token`                      | Token for the console and admin API           |
| `PROVIDER_TIMEOUT_MS` | `5000`                                   | Provider timeout per attempt                  |
| `ALPHA_BASE_URL`      | `http://127.0.0.1:9001/v1`               | Alpha provider endpoint                       |
| `ALPHA_API_KEY`       | `provider-key-alpha`                     | Alpha provider key                            |
| `BETA_BASE_URL`       | `http://127.0.0.1:9002/v1`               | Beta provider endpoint                        |
| `BETA_API_KEY`        | `provider-key-beta`                      | Beta provider key                             |
| `PRISM_CONFIG_FILE`   | `data/gateway_config.json`               | Providers, aliases, fallbacks, retry settings |
| `PRISM_PRICING_FILE`  | `data/model_pricing.json`                | Model prices per million tokens               |
| `PRISM_SEED_FILE`     | `data/seed_keys.json`                    | Virtual keys created at startup               |
| `PRISM_SEED_ENABLED`  | `true`                                   | `false` disables virtual key creation         |

## API

### Chat completions

`POST /v1/chat/completions`

```bash
curl -i http://127.0.0.1:8080/v1/chat/completions \
  -H 'Authorization: Bearer prism-sk-search-1a2b3c' \
  -H 'Content-Type: application/json' \
  -d '{"model":"fast","messages":[{"role":"user","content":"What is a message queue?"}]}'
```

| Response header    | Meaning                                    |
|--------------------|--------------------------------------------|
| `x-prism-provider` | Provider and model, or `cache`             |
| `x-prism-cache`    | `hit` or `miss`                            |
| `x-prism-fallback` | `true` when a fallback model answered      |
| `x-prism-cost-usd` | Request cost; not sent on streams          |
| `X-Correlation-Id` | Request ID in the logs and `request_logs`  |

Add `"stream": true` to receive server-sent events ending with `data: [DONE]`.

### Administration

All endpoints require `X-Prism-Admin-Token`.

| Method | Endpoint                         | Purpose                       |
|--------|----------------------------------|-------------------------------|
| GET    | `/admin/usage?key={virtual-key}` | Current month usage and spend |
| GET    | `/admin/logs?key={key}&limit=50` | Recent requests, at most 100  |
| GET    | `/admin/cache/stats`             | Cache hits, misses, hit rate  |

Health probes are available without a token at `/actuator/health/liveness` and `/actuator/health/readiness`.

### Errors

Errors use the OpenAI structure: `{"error":{"message","type","code"}}`.

| Status | Codes                                    |
|--------|------------------------------------------|
| 400    | `invalid_request_error`                  |
| 401    | `authentication_error`                   |
| 403    | `model_not_allowed`                      |
| 404    | `not_found_error`                        |
| 429    | `rate_limit_exceeded`, `budget_exceeded` |
| 502    | `upstream_error`                         |
| 503    | `service_unavailable`                    |

## Architecture

```text
Client / operations console
   |
web         filters, admin token check, controllers, SSE writer, error handling
   |
service     authentication, routing, rate limits, budgets, cache, cost
   |-- provider      failover executor --> OpenAI-compatible adapter --> alpha, beta
   |
repository  JPA repositories
   |
PostgreSQL, Redis
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the request path and concurrency behaviour.

## Tests and verification

```bash
./gradlew test
```

Tests use H2 in PostgreSQL compatibility mode, stub HTTP providers and a substituted rate limiter; they need no external services. They include the routing cases in `data/routing_eval.jsonl`.

Against a running gateway:

```bash
python3 scripts/smoke_test.py
python3 scripts/load_test.py
```

Simulate a provider outage and recovery:

```bash
curl -X POST http://127.0.0.1:9001/admin/config -H 'Content-Type: application/json' -d '{"mode":"down"}'
curl -X POST http://127.0.0.1:9001/admin/config -H 'Content-Type: application/json' -d '{"mode":"ok"}'
```

Record release results in [docs/VERIFICATION_REPORT.md](docs/VERIFICATION_REPORT.md).

## Known limitations

- Simultaneous requests can overshoot a monthly budget, because cost is recorded after the provider responds.
- `tokens_per_minute` and the `degradation` settings are stored but not enforced.
- Streams use the primary model only, and interrupted streams are logged but not billed.
- Cache matching is based on shared words, not embeddings. It ignores word order, temperature and token limits, entries do not expire, and only single-message requests are cached.
- Cache statistics are per instance and reset on restart.
- Virtual keys are stored unhashed, and administration uses one shared token. Use OIDC, key hashing, TLS and a secret manager before production exposure.
