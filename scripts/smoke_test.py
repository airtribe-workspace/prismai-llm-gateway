import argparse
import json
import sys
import urllib.error
import urllib.request
import uuid

REQUIRED_HEADERS = ("x-prism-provider", "x-prism-cache", "x-prism-fallback", "x-prism-cost-usd")


def call(url, key, body):
    request = urllib.request.Request(
        url + "/v1/chat/completions",
        data=json.dumps(body).encode(),
        headers={"Authorization": "Bearer " + key, "Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, lowercase(response.headers), response.read().decode()
    except urllib.error.HTTPError as error:
        return error.code, lowercase(error.headers), error.read().decode()


def lowercase(headers):
    return {name.lower(): value for name, value in headers.items()}


def check(name, passed, detail):
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
    if not passed:
        sys.exit(str(detail))


def main():
    parser = argparse.ArgumentParser(description="Contract smoke test for the gateway data plane")
    parser.add_argument("--url", default="http://127.0.0.1:8080")
    parser.add_argument("--key", default="prism-sk-search-1a2b3c")
    parser.add_argument("--model", default="fast")
    args = parser.parse_args()

    message = {"role": "user", "content": f"Smoke test {uuid.uuid4().hex}: explain a message queue briefly."}
    body = {"model": args.model, "messages": [message]}

    status, headers, text = call(args.url, args.key, body)
    check("completion succeeds", status == 200, (status, text))
    payload = json.loads(text)
    check("response contract", "choices" in payload and "usage" in payload, payload)
    check("gateway headers", all(name in headers for name in REQUIRED_HEADERS), headers)
    check("first request misses the cache", headers["x-prism-cache"] == "miss", headers)

    status, headers, text = call(args.url, args.key, body)
    check("repeated request hits the cache", status == 200 and headers.get("x-prism-cache") == "hit", (status, text))

    status, headers, text = call(args.url, args.key, {**body, "stream": True})
    check("stream terminates correctly", status == 200 and text.count("data: [DONE]") == 1, (status, text))


if __name__ == "__main__":
    main()
