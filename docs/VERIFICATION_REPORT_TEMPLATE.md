# PrismAI verification report

> Fill this file with actual output from the environment. Never substitute estimated or fabricated results.

## Environment
- Commit:
- Java:
- Maven:
- Docker:
- PostgreSQL:
- Redis:

## Smoke test
Command:
```bash
python3 scripts/smoke_test.py --url http://localhost:8080 --key prism-sk-search-1a2b3c --model fast
```
Actual output:

## Load test
Command:
```bash
python3 scripts/load_test.py --url http://localhost:8080 --key prism-sk-free-7g8h9i --model fast --requests 30 --concurrency 10 --rpm-limit 10
```
- Accepted:
- Rejected:
- Over-admission:
- Client cost:
- Usage API cost:
- Average latency:
- p95 latency:

## Routing evaluation
Command: `python3 scripts/routing_eval.py`
- Total cases:
- Correct:
- Accuracy:
- Misses and explanation:

## Failure drill
- Alpha down:
- Fallback header:
- Alpha slow:
- Timeout:
- Alpha flaky:
- Recovery:

## Cache evaluation
- Exact repeat:
- Password-reset paraphrase:
- Annual-refund paraphrase:
- 2FA near-miss:
- Cross-tenant isolation:

## Known limitations
List remaining issues and follow-up work.
