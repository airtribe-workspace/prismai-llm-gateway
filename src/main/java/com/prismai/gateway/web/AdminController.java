package com.prismai.gateway.web;

import com.prismai.gateway.domain.RequestLog;
import com.prismai.gateway.repository.RequestLogRepository;
import com.prismai.gateway.service.SemanticCacheService;
import com.prismai.gateway.service.UsageService;
import com.prismai.gateway.web.dto.CacheStats;
import com.prismai.gateway.web.dto.UsageSummary;
import org.springframework.data.domain.Limit;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {
    private static final int MAX_LOGS = 100;

    private final RequestLogRepository logs;
    private final UsageService usage;
    private final SemanticCacheService cache;

    public AdminController(RequestLogRepository logs, UsageService usage, SemanticCacheService cache) {
        this.logs = logs;
        this.usage = usage;
        this.cache = cache;
    }

    @GetMapping("/logs")
    public List<RequestLog> logs(@RequestParam(required = false) String key,
                                 @RequestParam(defaultValue = "100") int limit) {
        Limit maximum = Limit.of(Math.clamp(limit, 1, MAX_LOGS));
        return StringUtils.hasText(key)
                ? logs.findByVirtualKeyOrderByCreatedAtDesc(key, maximum)
                : logs.findAllByOrderByCreatedAtDesc(maximum);
    }

    @GetMapping("/usage")
    public UsageSummary usage(@RequestParam String key) {
        return usage.currentMonth(key);
    }

    @GetMapping("/cache/stats")
    public CacheStats cacheStats() {
        return cache.stats();
    }
}
