#!/usr/bin/env python3
"""OpenAI-compatible mock upstream with deterministic failure injection."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import argparse, json, random, time, uuid

STATE = {"mode":"ok","latency_ms":0,"fail_rate":0.0}
NAME = "alpha"

class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args): pass
    def send_json(self, status, value):
        body=json.dumps(value).encode()
        self.send_response(status); self.send_header("Content-Type","application/json")
        self.send_header("Content-Length",str(len(body))); self.end_headers(); self.wfile.write(body)
    def do_POST(self):
        length=int(self.headers.get("Content-Length","0")); body=json.loads(self.rfile.read(length) or b"{}")
        if self.path=="/admin/config":
            STATE.update(body); self.send_json(200,STATE); return
        if self.path!="/v1/chat/completions": self.send_json(404,{"error":"not found"}); return
        if STATE["mode"]=="down": self.send_json(503,{"error":"provider down"}); return
        if random.random()<float(STATE["fail_rate"]): self.send_json(503,{"error":"injected failure"}); return
        time.sleep(float(STATE["latency_ms"])/1000)
        model=body.get("model","unknown"); messages=body.get("messages",[])
        prompt=" ".join(str(m.get("content","")) for m in messages)
        answer=f"[{NAME}/{model}] Mock response: {prompt[:180]}"
        prompt_tokens=max(1,len(prompt.split())); completion_tokens=max(1,len(answer.split()))
        if body.get("stream"):
            self.send_response(200); self.send_header("Content-Type","text/event-stream"); self.send_header("Cache-Control","no-cache"); self.end_headers()
            words=answer.split()
            for word in words:
                chunk={"id":"chatcmpl-"+uuid.uuid4().hex[:12],"object":"chat.completion.chunk","choices":[{"index":0,"delta":{"content":word+" "},"finish_reason":None}]}
                self.wfile.write(("data: "+json.dumps(chunk)+"\n\n").encode()); self.wfile.flush(); time.sleep(.02)
            final={"id":"chatcmpl-final","object":"chat.completion.chunk","choices":[{"index":0,"delta":{},"finish_reason":"stop"}],"usage":{"prompt_tokens":prompt_tokens,"completion_tokens":completion_tokens,"total_tokens":prompt_tokens+completion_tokens}}
            self.wfile.write(("data: "+json.dumps(final)+"\n\n").encode()); self.wfile.flush()
            self.wfile.write(b"data: [DONE]\n\n"); self.wfile.flush(); return
        self.send_json(200,{"id":"chatcmpl-"+uuid.uuid4().hex[:12],"object":"chat.completion","created":int(time.time()),"model":model,
            "choices":[{"index":0,"message":{"role":"assistant","content":answer},"finish_reason":"stop"}],
            "usage":{"prompt_tokens":prompt_tokens,"completion_tokens":completion_tokens,"total_tokens":prompt_tokens+completion_tokens}})
    def do_GET(self):
        if self.path=="/health": self.send_json(200,{"status":"ok","provider":NAME}); return
        self.send_json(404,{"error":"not found"})

def main():
    global NAME
    ap=argparse.ArgumentParser();ap.add_argument("--port",type=int,default=9001);ap.add_argument("--name",default="alpha")
    args=ap.parse_args();NAME=args.name
    print(f"Mock provider {NAME} listening on :{args.port}")
    ThreadingHTTPServer(("0.0.0.0",args.port),Handler).serve_forever()
if __name__=="__main__": main()
