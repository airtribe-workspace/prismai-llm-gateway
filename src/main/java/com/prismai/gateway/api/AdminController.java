package com.prismai.gateway.api;

import com.prismai.gateway.domain.MonthlyUsage;
import com.prismai.gateway.domain.RequestLog;
import com.prismai.gateway.repository.MonthlyUsageRepository;
import com.prismai.gateway.repository.RequestLogRepository;
import com.prismai.gateway.service.SemanticCacheService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.YearMonth;
import java.util.*;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private final RequestLogRepository logs;private final MonthlyUsageRepository usage;
    private final SemanticCacheService cache;private final String token;
    public AdminController(RequestLogRepository logs,MonthlyUsageRepository usage,SemanticCacheService cache,
                           org.springframework.core.env.Environment env){
        this.logs=logs;this.usage=usage;this.cache=cache;this.token=env.getProperty("prism.admin-token","prism-admin-demo");
    }
    private void authorize(String supplied){if(!token.equals(supplied))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid admin token");}
    @GetMapping("/logs") public List<RequestLog> logs(@RequestHeader(value="X-Prism-Admin-Token",required=false)String t,
            @RequestParam(required=false)String key,@RequestParam(defaultValue="100")int limit){
        authorize(t);List<RequestLog> all=key==null?logs.findTop100ByOrderByCreatedAtDesc():logs.findTop100ByVirtualKeyOrderByCreatedAtDesc(key);
        return all.stream().limit(Math.max(1,Math.min(limit,100))).toList();
    }
    @GetMapping("/usage") public Map<String,Object> usage(@RequestHeader(value="X-Prism-Admin-Token",required=false)String t,
            @RequestParam String key){
        authorize(t);MonthlyUsage u=usage.findByVirtualKeyAndMonthKey(key,YearMonth.now().toString()).orElse(new MonthlyUsage(key,YearMonth.now().toString()));
        return Map.of("key",key,"from",YearMonth.now().atDay(1).toString(),"to",YearMonth.now().atEndOfMonth().toString(),
                "requests",u.getRequestCount(),"prompt_tokens",u.getPromptTokens(),"completion_tokens",u.getCompletionTokens(),
                "cost_usd",u.getCostUsd(),"cache_hits",u.getCacheHits());
    }
    @GetMapping("/cache/stats") public Map<String,Object> cacheStats(@RequestHeader(value="X-Prism-Admin-Token",required=false)String t){authorize(t);return cache.stats();}
}
