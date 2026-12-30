# Verification report

Record actual output from the target environment for each release.

## Environment

| Item       | Value |
|------------|-------|
| Commit     |       |
| Java       |       |
| Gradle     |       |
| PostgreSQL |       |
| Redis      |       |

## Automated tests

```bash
./gradlew test
```

Result:

## Smoke test

```bash
python3 scripts/smoke_test.py --url http://127.0.0.1:8080 --key prism-sk-search-1a2b3c --model fast
```

Result:

## Load test

```bash
python3 scripts/load_test.py --url http://127.0.0.1:8080 --key prism-sk-free-7g8h9i --model fast --requests 30 --concurrency 10 --rpm-limit 10
```

| Metric          | Value |
|-----------------|-------|
| Accepted        |       |
| Rate limited    |       |
| Over-admission  |       |
| Average latency |       |
| p95 latency     |       |

The limiter uses fixed one-minute windows. Start the run early in a minute so that it does not span two windows.

## Failover

| Scenario           | Expected                            | Result |
|--------------------|-------------------------------------|--------|
| Alpha down         | Served by beta, fallback header set |        |
| Alpha slow         | Timeout, then served by beta        |        |
| Alpha intermittent | Retried, then served                |        |
| Alpha restored     | Served by alpha                     |        |

## Response cache

| Scenario                | Expected                   | Result |
|-------------------------|----------------------------|--------|
| Exact repeat            | Hit                        |        |
| Paraphrase              | Depends on threshold       |        |
| Similar, different task | Miss                       |        |
| Same prompt, new tenant | Miss                       |        |
