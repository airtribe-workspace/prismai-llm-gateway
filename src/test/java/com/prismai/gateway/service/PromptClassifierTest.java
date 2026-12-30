package com.prismai.gateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prismai.gateway.service.PromptClassifier.Difficulty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PromptClassifierTest {
    private final PromptClassifier classifier = new PromptClassifier();

    @ParameterizedTest
    @MethodSource("evaluationCases")
    void routesEvaluationCaseToExpectedTier(JsonNode testCase) {
        Difficulty expected = "smart".equals(testCase.path("expected_tier").asText())
                ? Difficulty.COMPLEX : Difficulty.SIMPLE;
        assertEquals(expected, classifier.classify(testCase.path("prompt").asText()).difficulty());
    }

    static List<JsonNode> evaluationCases() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        try (var cases = mapper.readerFor(JsonNode.class)
                .<JsonNode>readValues(Files.readString(Path.of("data/routing_eval.jsonl")))) {
            return cases.readAll();
        }
    }
}
