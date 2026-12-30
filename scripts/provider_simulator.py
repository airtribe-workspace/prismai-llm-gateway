import argparse
import json
import random
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

STATE = {"mode": "ok", "latency_ms": 0, "fail_rate": 0.0}


class Handler(BaseHTTPRequestHandler):
    provider_name = "alpha"

    def log_message(self, format, *args):
        pass

    def do_GET(self):
        if self.path == "/health":
            self.send_json(200, {"status": "ok", "provider": self.provider_name})
        else:
            self.send_json(404, {"error": "not found"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        body = json.loads(self.rfile.read(length) or b"{}")
        if self.path == "/admin/config":
            STATE.update(body)
            self.send_json(200, STATE)
        elif self.path == "/v1/chat/completions":
            self.complete(body)
        else:
            self.send_json(404, {"error": "not found"})

    def complete(self, body):
        if STATE["mode"] == "down":
            self.send_json(503, {"error": "provider down"})
            return
        if random.random() < float(STATE["fail_rate"]):
            self.send_json(503, {"error": "injected failure"})
            return
        time.sleep(float(STATE["latency_ms"]) / 1000)
        model = body.get("model", "unknown")
        prompt = " ".join(str(message.get("content", "")) for message in body.get("messages", []))
        answer = f"[{self.provider_name}/{model}] Simulated response: {prompt[:180]}"
        prompt_tokens = max(1, len(prompt.split()))
        completion_tokens = max(1, len(answer.split()))
        usage = {
            "prompt_tokens": prompt_tokens,
            "completion_tokens": completion_tokens,
            "total_tokens": prompt_tokens + completion_tokens,
        }
        if body.get("stream"):
            self.stream_answer(answer, usage)
            return
        self.send_json(200, {
            "id": completion_id(),
            "object": "chat.completion",
            "created": int(time.time()),
            "model": model,
            "choices": [{
                "index": 0,
                "message": {"role": "assistant", "content": answer},
                "finish_reason": "stop",
            }],
            "usage": usage,
        })

    def stream_answer(self, answer, usage):
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Cache-Control", "no-cache")
        self.end_headers()
        chunk_id = completion_id()
        for word in answer.split():
            self.send_event(json.dumps(chunk(chunk_id, {"content": word + " "}, None)))
            time.sleep(0.02)
        self.send_event(json.dumps({**chunk(chunk_id, {}, "stop"), "usage": usage}))
        self.send_event("[DONE]")

    def send_event(self, data):
        self.wfile.write(f"data: {data}\n\n".encode())
        self.wfile.flush()

    def send_json(self, status, value):
        body = json.dumps(value).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


def completion_id():
    return "chatcmpl-" + uuid.uuid4().hex[:12]


def chunk(chunk_id, delta, finish_reason):
    return {
        "id": chunk_id,
        "object": "chat.completion.chunk",
        "choices": [{"index": 0, "delta": delta, "finish_reason": finish_reason}],
    }


def main():
    parser = argparse.ArgumentParser(description="OpenAI-compatible provider simulator with failure injection")
    parser.add_argument("--port", type=int, default=9001)
    parser.add_argument("--name", default="alpha")
    args = parser.parse_args()
    Handler.provider_name = args.name
    print(f"Provider simulator {args.name} listening on :{args.port}", flush=True)
    ThreadingHTTPServer(("0.0.0.0", args.port), Handler).serve_forever()


if __name__ == "__main__":
    main()
