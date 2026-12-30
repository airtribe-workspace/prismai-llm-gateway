package com.prismai.gateway.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class PromptClassifier {
    private static final List<String> REASONING_SIGNALS = List.of(
            "prove", "proof", "derive", "estimate", "architecture", "design", "trade-off", "tradeoff",
            "compare", "recommend", "distributed", "consistency", "algorithm", "complexity",
            "debug", "diagnose", "migration", "rollback", "reasoning", "anomaly", "quorum");
    private static final List<String> DIAGNOSIS_PHRASES = List.of("why can", "how would you", "in order of likelihood");
    private static final List<String> LOOKUP_SIGNALS = List.of(
            "extract", "translate", "rewrite", "capital of", "convert", "what does",
            "who is on call", "timestamp of the first error");

    public Decision classify(String prompt) {
        String text = prompt.toLowerCase(Locale.ROOT);
        for (String signal : REASONING_SIGNALS) {
            if (text.contains(signal)) {
                return new Decision(Difficulty.COMPLEX, "complex reasoning signal: " + signal);
            }
        }
        if (DIAGNOSIS_PHRASES.stream().anyMatch(text::contains)) {
            return new Decision(Difficulty.COMPLEX, "multi-step reasoning or diagnosis phrasing");
        }
        if (LOOKUP_SIGNALS.stream().anyMatch(text::contains)) {
            return new Decision(Difficulty.SIMPLE, "lookup, extraction or transformation");
        }
        return new Decision(Difficulty.SIMPLE, "no high-complexity reasoning signals detected");
    }

    public enum Difficulty {
        SIMPLE, COMPLEX;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Decision(Difficulty difficulty, String reason) {}
}
