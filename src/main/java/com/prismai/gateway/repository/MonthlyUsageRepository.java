package com.prismai.gateway.repository;

import com.prismai.gateway.domain.MonthlyUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Optional;

public interface MonthlyUsageRepository extends JpaRepository<MonthlyUsage, Long> {
    Optional<MonthlyUsage> findByVirtualKeyAndMonthKey(String virtualKey, String monthKey);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO monthly_usage
              (virtual_key, month_key, request_count, prompt_tokens, completion_tokens, cost_usd, cache_hits)
            VALUES (:virtualKey, :monthKey, 0, 0, 0, 0, 0)
            ON CONFLICT DO NOTHING
            """)
    void createIfAbsent(String virtualKey, String monthKey);

    @Modifying
    @Query("""
            UPDATE MonthlyUsage u
               SET u.requestCount = u.requestCount + 1,
                   u.promptTokens = u.promptTokens + :promptTokens,
                   u.completionTokens = u.completionTokens + :completionTokens,
                   u.costUsd = u.costUsd + :costUsd,
                   u.cacheHits = u.cacheHits + :cacheHits
             WHERE u.virtualKey = :virtualKey AND u.monthKey = :monthKey
            """)
    void increment(String virtualKey, String monthKey, long promptTokens, long completionTokens,
                   BigDecimal costUsd, long cacheHits);
}
