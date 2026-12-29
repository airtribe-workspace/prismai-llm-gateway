package com.prismai.gateway.service;

import com.prismai.gateway.domain.TenantKey;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.List;

/**
 * Redis INCR + EXPIRE is executed as one Lua operation, avoiding the classic
 * read-then-write race that permits concurrent over-admission.
 */
@Service
public class RateLimitService {
    private final StringRedisTemplate redis;
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>(
            "local n=redis.call('INCR',KEYS[1]); if n==1 then redis.call('EXPIRE',KEYS[1],60) end; return n",Long.class);
    public RateLimitService(StringRedisTemplate redis){this.redis=redis;}
    public void admit(TenantKey tenant){
        String key="prism:rpm:"+tenant.getVirtualKey()+":"+java.time.Instant.now().getEpochSecond()/60;
        Long count=redis.execute(SCRIPT,List.of(key));
        if(count!=null && count>tenant.getRequestsPerMinute())
            throw new PrismException(HttpStatus.TOO_MANY_REQUESTS,"rate_limit_exceeded","Requests-per-minute limit exceeded");
    }
}
