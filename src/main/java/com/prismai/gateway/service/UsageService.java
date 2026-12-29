package com.prismai.gateway.service;

import com.prismai.gateway.domain.MonthlyUsage;
import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.repository.MonthlyUsageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.YearMonth;

@Service
public class UsageService {
    private final MonthlyUsageRepository repository;
    public UsageService(MonthlyUsageRepository repository){this.repository=repository;}
    public BigDecimal currentSpend(String key){
        return repository.findByVirtualKeyAndMonthKey(key,YearMonth.now().toString())
                .map(MonthlyUsage::getCostUsd).orElse(BigDecimal.ZERO);
    }
    public void checkBudget(TenantKey tenant){
        BigDecimal spend=currentSpend(tenant.getVirtualKey());
        if(spend.compareTo(tenant.getMonthlyBudgetUsd())>=0)
            throw new PrismException(HttpStatus.TOO_MANY_REQUESTS,"budget_exceeded",
                    "Monthly budget exhausted for team "+tenant.getTeam());
    }
    @Transactional
    public void record(String key,int prompt,int completion,BigDecimal cost,boolean cacheHit){
        String month=YearMonth.now().toString();
        MonthlyUsage usage=repository.findByVirtualKeyAndMonthKey(key,month).orElseGet(()->new MonthlyUsage(key,month));
        usage.add(prompt,completion,cost,cacheHit);
        repository.save(usage);
    }
}
