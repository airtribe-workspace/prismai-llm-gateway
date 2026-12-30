package com.prismai.gateway.service;

import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.exception.PrismException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

@Service
public class RateLimitService {
    private static final int WINDOW_SECONDS = 60;
    private static final RedisScript<Long> INCREMENT_WINDOW = new DefaultRedisScript<>("""
            if redis.call('INCR', KEYS[1]) == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return tonumber(redis.call('GET', KEYS[1]))
            """, Long.class);

    private final StringRedisTemplate redis;
    private final Clock clock;

    public RateLimitService(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    public void admit(TenantKey tenant) {
        long window = clock.instant().getEpochSecond() / WINDOW_SECONDS;
        String key = "prism:rpm:" + tenant.getVirtualKey() + ":" + window;
        Long count = redis.execute(INCREMENT_WINDOW, List.of(key), String.valueOf(WINDOW_SECONDS));
        if (count != null && count > tenant.getRequestsPerMinute()) {
            throw new PrismException(HttpStatus.TOO_MANY_REQUESTS, "rate_limit_exceeded",
                    "Requests-per-minute limit exceeded");
        }
    }
}
