package com.prismai.gateway.service;

import com.prismai.gateway.domain.MonthlyUsage;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.exception.PrismException;
import com.prismai.gateway.repository.MonthlyUsageRepository;
import com.prismai.gateway.web.dto.UsageSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;

@Service
public class UsageService {
    private final MonthlyUsageRepository usage;
    private final Clock clock;

    public UsageService(MonthlyUsageRepository usage, Clock clock) {
        this.usage = usage;
        this.clock = clock;
    }

    public void checkBudget(TenantKey tenant) {
        BigDecimal spend = find(tenant.getVirtualKey(), YearMonth.now(clock)).getCostUsd();
        if (spend.compareTo(tenant.getMonthlyBudgetUsd()) >= 0) {
            throw new PrismException(HttpStatus.TOO_MANY_REQUESTS, "budget_exceeded",
                    "Monthly budget exhausted for team " + tenant.getTeam());
        }
    }

    @Transactional
    public void recordCompletion(String virtualKey, int promptTokens, int completionTokens, BigDecimal costUsd) {
        increment(virtualKey, promptTokens, completionTokens, costUsd, 0);
    }

    @Transactional
    public void recordCacheHit(String virtualKey) {
        increment(virtualKey, 0, 0, BigDecimal.ZERO, 1);
    }

    public UsageSummary currentMonth(String virtualKey) {
        YearMonth month = YearMonth.now(clock);
        return UsageSummary.of(virtualKey, month, find(virtualKey, month));
    }

    private void increment(String virtualKey, long promptTokens, long completionTokens, BigDecimal costUsd, long cacheHits) {
        String month = YearMonth.now(clock).toString();
        usage.createIfAbsent(virtualKey, month);
        usage.increment(virtualKey, month, promptTokens, completionTokens, costUsd, cacheHits);
    }

    private MonthlyUsage find(String virtualKey, YearMonth month) {
        return usage.findByVirtualKeyAndMonthKey(virtualKey, month.toString())
                .orElseGet(() -> new MonthlyUsage(virtualKey, month.toString()));
    }
}
