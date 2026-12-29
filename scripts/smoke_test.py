#!/usr/bin/env python3
"""Basic contract smoke test for the PrismAI data plane."""
import argparse, json, urllib.request, urllib.error
def call(url,key,body):
    req=urllib.request.Request(url+"/v1/chat/completions",data=json.dumps(body).encode(),headers={"Authorization":"Bearer "+key,"Content-Type":"application/json"})
    try:
        with urllib.request.urlopen(req,timeout=20) as r:return r.status,dict(r.headers),r.read().decode()
    except urllib.error.HTTPError as e:return e.code,dict(e.headers),e.read().decode()
def main():
    p=argparse.ArgumentParser();p.add_argument("--url",default="http://localhost:8080");p.add_argument("--key",default="prism-sk-search-1a2b3c");p.add_argument("--model",default="fast");a=p.parse_args()
    status,h,b=call(a.url,a.key,{"model":a.model,"messages":[{"role":"user","content":"Smoke test: explain a message queue briefly."}]})
    assert status==200,(status,b);data=json.loads(b);assert "choices" in data and "usage" in data
    for name in ("x-prism-provider","x-prism-cache","x-prism-fallback","x-prism-cost-usd"): assert name in {k.lower():v for k,v in h.items()},name
    print("PASS: non-streaming response and Prism headers")
    status,h,b=call(a.url,a.key,{"model":a.model,"messages":[{"role":"user","content":"Smoke test: explain a message queue briefly."}]})
    assert status==200 and h.get("x-prism-cache")=="hit",(status,h,b)
    print("PASS: identical prompt cache hit")
if __name__=="__main__":main()
