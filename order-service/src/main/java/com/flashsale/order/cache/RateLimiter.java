package com.flashsale.order.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimiter {

    private final StringRedisTemplate redis;

    public boolean isAllowed(String key, int maxRequests, int windowSeconds) {
        try {
            long windowNumber = System.currentTimeMillis() / 1000 / windowSeconds;
            String redisKey = "rate:" + key + ":" + windowNumber;

            Long count = redis.opsForValue().increment(redisKey);
            if (count != null && count == 1L) {
                redis.expire(redisKey, Duration.ofSeconds(windowSeconds + 1L));
            }
            return count == null || count <= maxRequests;
        } catch (Exception e) {
            // If Redis is down we allow the request. Stock safety does not depend on Redis.
            log.warn("Rate limiter could not reach Redis, allowing request: {}", e.getMessage());
            return true;
        }
    }
}
