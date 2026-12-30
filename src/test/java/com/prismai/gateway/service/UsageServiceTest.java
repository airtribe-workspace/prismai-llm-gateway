package com.prismai.gateway.service;

import com.prismai.gateway.web.dto.UsageSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class UsageServiceTest {
    private static final String KEY = "concurrent-usage";

    @Autowired
    private UsageService usage;

    @Test
    void concurrentUpdatesAreNotLost() throws Exception {
        try (var executor = Executors.newFixedThreadPool(8)) {
            var updates = IntStream.range(0, 100)
                    .mapToObj(i -> executor.submit(() -> usage.recordCompletion(KEY, 2, 3, new BigDecimal("0.0000000001"))))
                    .toList();
            for (var update : updates) {
                update.get();
            }
        }

        UsageSummary summary = usage.currentMonth(KEY);
        assertEquals(100, summary.requests());
        assertEquals(200, summary.promptTokens());
        assertEquals(300, summary.completionTokens());
        assertEquals(0, new BigDecimal("0.00000001").compareTo(summary.costUsd()));
    }
}
