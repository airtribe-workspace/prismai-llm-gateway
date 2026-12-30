import argparse
import concurrent.futures
import json
import statistics
import sys
import time
import urllib.error
import urllib.request


def send(url, key, model, number):
    message = {"role": "user", "content": f"load-test unique request number {number} explain API gateway"}
    request = urllib.request.Request(
        url + "/v1/chat/completions",
        data=json.dumps({"model": model, "messages": [message]}).encode(),
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json"},
    )
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            response.read()
            cost = float(response.headers.get("x-prism-cost-usd", "0"))
            return response.status, cost, time.perf_counter() - started
    except urllib.error.HTTPError as error:
        return error.code, 0.0, time.perf_counter() - started


def main():
    parser = argparse.ArgumentParser(description="Concurrent burst test for requests-per-minute admission")
    parser.add_argument("--url", default="http://127.0.0.1:8080")
    parser.add_argument("--key", default="prism-sk-free-7g8h9i")
    parser.add_argument("--model", default="fast")
    parser.add_argument("--requests", type=int, default=30)
    parser.add_argument("--concurrency", type=int, default=10)
    parser.add_argument("--rpm-limit", type=int, default=10)
    args = parser.parse_args()

    with concurrent.futures.ThreadPoolExecutor(max_workers=args.concurrency) as executor:
        results = list(executor.map(lambda n: send(args.url, args.key, args.model, n), range(args.requests)))

    statuses = [status for status, _, _ in results]
    durations = sorted(duration for _, _, duration in results)
    accepted = sum(status < 300 for status in statuses)
    print(json.dumps({
        "sent": len(results),
        "accepted": accepted,
        "rate_limited": statuses.count(429),
        "other_failures": len(results) - accepted - statuses.count(429),
        "rpm_limit": args.rpm_limit,
        "over_admission": max(0, accepted - args.rpm_limit),
        "client_cost_usd": round(sum(cost for _, cost, _ in results), 10),
        "avg_latency_ms": round(statistics.mean(durations) * 1000, 2),
        "p95_latency_ms": round(durations[int(0.95 * (len(durations) - 1))] * 1000, 2),
    }, indent=2))
    if accepted > args.rpm_limit:
        sys.exit("FAIL: over-admission")


if __name__ == "__main__":
    main()
