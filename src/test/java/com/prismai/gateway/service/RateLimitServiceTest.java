package com.prismai.gateway.service;

import com.prismai.gateway.domain.TenantKey;
import com.prismai.gateway.exception.PrismException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimitServiceTest {
    private static final Instant NOW = Instant.ofEpochSecond(120);

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final RateLimitService limits = new RateLimitService(redis, Clock.fixed(NOW, ZoneOffset.UTC));
    private final TenantKey tenant = new TenantKey("key", "team", BigDecimal.ONE, 2, 100, false, 0.9, List.of("fast"), NOW);

    @Test
    void admitsUpToTheLimitAndRejectsBeyondIt() {
        when(redis.execute(ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of("prism:rpm:key:2")), eq("60"))).thenReturn(2L, 3L);

        assertDoesNotThrow(() -> limits.admit(tenant));
        PrismException rejected = assertThrows(PrismException.class, () -> limits.admit(tenant));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, rejected.status());
        assertEquals("rate_limit_exceeded", rejected.code());
    }
}
