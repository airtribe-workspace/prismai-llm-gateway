#!/usr/bin/env python3
"""Concurrent burst test; accepted request count must not exceed configured RPM."""
import argparse,json,urllib.request,urllib.error,concurrent.futures,time,statistics
def one(url,key,model,n):
    body={"model":model,"messages":[{"role":"user","content":f"load-test unique request number {n} explain API gateway"}]}
    req=urllib.request.Request(url+"/v1/chat/completions",data=json.dumps(body).encode(),headers={"Authorization":"Bearer "+key,"Content-Type":"application/json"})
    start=time.perf_counter()
    try:
        with urllib.request.urlopen(req,timeout=30) as r:
            data=json.loads(r.read());return r.status,float(r.headers.get("x-prism-cost-usd","0")),data.get("usage",{}),time.perf_counter()-start
    except urllib.error.HTTPError as e:return e.code,0,{},time.perf_counter()-start
def main():
    p=argparse.ArgumentParser();p.add_argument("--url",default="http://localhost:8080");p.add_argument("--key",default="prism-sk-free-7g8h9i");p.add_argument("--model",default="fast");p.add_argument("--requests",type=int,default=30);p.add_argument("--concurrency",type=int,default=10);p.add_argument("--rpm-limit",type=int,default=10);a=p.parse_args()
    with concurrent.futures.ThreadPoolExecutor(max_workers=a.concurrency) as ex:r=list(ex.map(lambda n:one(a.url,a.key,a.model,n),range(a.requests)))
    accepted=sum(x[0]<300 for x in r);dur=[x[3] for x in r]
    print(json.dumps({"sent":len(r),"accepted":accepted,"rejected":len(r)-accepted,"rpm_limit":a.rpm_limit,"over_admission":max(0,accepted-a.rpm_limit),"client_cost_usd":round(sum(x[1] for x in r),10),"avg_latency_ms":round(statistics.mean(dur)*1000,2),"p95_latency_ms":round(sorted(dur)[int(.95*(len(dur)-1))]*1000,2)},indent=2))
    if accepted>a.rpm_limit: raise SystemExit("FAIL: over-admission")
if __name__=="__main__":main()
