package com.prismai.gateway.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="monthly_usage", uniqueConstraints=@UniqueConstraint(columnNames={"virtualKey","monthKey"}))
public class MonthlyUsage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String virtualKey;
    @Column(nullable=false) private String monthKey;
    @Column(nullable=false) private long requestCount;
    @Column(nullable=false) private long promptTokens;
    @Column(nullable=false) private long completionTokens;
    @Column(nullable=false, precision=18, scale=10) private BigDecimal costUsd=BigDecimal.ZERO;
    @Column(nullable=false) private long cacheHits;
    protected MonthlyUsage(){}
    public MonthlyUsage(String key,String month){virtualKey=key;monthKey=month;}
    public void add(long prompt,long completion,BigDecimal cost,boolean hit){
        requestCount++; promptTokens+=prompt; completionTokens+=completion;
        costUsd=costUsd.add(cost); if(hit) cacheHits++;
    }
    public String getVirtualKey(){return virtualKey;} public String getMonthKey(){return monthKey;}
    public long getRequestCount(){return requestCount;} public long getPromptTokens(){return promptTokens;}
    public long getCompletionTokens(){return completionTokens;} public BigDecimal getCostUsd(){return costUsd;}
    public long getCacheHits(){return cacheHits;}
}
