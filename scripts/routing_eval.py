#!/usr/bin/env python3
"""One-command routing evaluation; labels are used only for scoring, never classification."""
import json, re, argparse
from pathlib import Path
HARD={"prove","proof","derive","estimate","architecture","design","trade-off","tradeoff","compare","recommend","distributed","consistency","algorithm","complexity","debug","diagnose","migration","rollback","reasoning","anomaly","quorum"}
EASY={"extract","translate","rewrite","capital of","convert","what does","who is on call","timestamp of the first error"}
def classify(prompt):
    p=prompt.lower()
    for term in HARD:
        if term in p: return "smart",f"complex reasoning signal: {term}"
    if "why can" in p or "how would you" in p or "in order of likelihood" in p:
        return "smart","multi-step reasoning phrasing"
    for term in EASY:
        if term in p: return "fast",f"lookup/transformation signal: {term}"
    return "fast","default low-complexity route"
def main():
    ap=argparse.ArgumentParser();ap.add_argument("--file",default="data/routing_eval.jsonl");args=ap.parse_args()
    rows=[json.loads(x) for x in Path(args.file).read_text().splitlines() if x.strip()]
    results=[];correct=0
    for row in rows:
        actual,reason=classify(row["prompt"]);ok=actual==row["expected_tier"];correct+=ok
        results.append({"id":row["id"],"expected":row["expected_tier"],"actual":actual,"correct":ok,"reason":reason})
    print(json.dumps({"total":len(rows),"correct":correct,"accuracy":round(correct/len(rows),4),"cases":results},indent=2))
if __name__=="__main__":main()
