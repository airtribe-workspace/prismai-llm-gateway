package com.prismai.gateway.service;

import org.springframework.stereotype.Component;
import java.util.Locale;
import java.util.Set;

/**
 * Deterministic, explainable heuristic classifier. It deliberately uses task
 * semantics (proof, architecture, trade-off, algorithm, diagnosis), not prompt
 * length alone. Replaceable by an ML classifier without changing gateway flow.
 */
@Component
public class PromptClassifier {
    private static final Set<String> HARD = Set.of(
            "prove","proof","derive","estimate","architecture","design","trade-off","tradeoff",
            "compare","recommend","distributed","consistency","algorithm","complexity",
            "debug","diagnose","migration","rollback","reasoning","anomaly","quorum"
    );
    public Decision classify(String prompt){
        String p=prompt.toLowerCase(Locale.ROOT);
        for(String signal:HARD) if(p.contains(signal))
            return new Decision("smart","complex reasoning signal: '"+signal+"'");
        if(p.contains("why can") || p.contains("how would you") || p.contains("in order of likelihood"))
            return new Decision("smart","multi-step reasoning or diagnosis phrasing");
        if(p.contains("extract") || p.contains("translate") || p.contains("rewrite")
                || p.contains("capital of") || p.contains("convert") || p.contains("what does")
                || p.contains("who is on call") || p.contains("timestamp of the first error"))
            return new Decision("fast","lookup, extraction, transformation, or simple explanation");
        return new Decision("fast","no high-complexity reasoning signals detected");
    }
    public record Decision(String tier,String reason){}
}
