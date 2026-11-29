package com.flashsale.order.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashsale.order.product.ProductResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductCache {

    private static final String PREFIX = "product:";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Value("${app.cache.product-ttl-seconds:15}")
    private long ttlSeconds;

    public Optional<ProductResponse> get(Long id) {
        try {
            String json = redis.opsForValue().get(PREFIX + id);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, ProductResponse.class));
        } catch (Exception e) {
            log.warn("Product cache read failed for id {}: {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    public void put(ProductResponse product) {
        try {
            redis.opsForValue().set(PREFIX + product.id(),
                    objectMapper.writeValueAsString(product), Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("Product cache write failed for id {}: {}", product.id(), e.getMessage());
        }
    }

    public void evict(Long id) {
        try {
            redis.delete(PREFIX + id);
        } catch (Exception e) {
            log.warn("Product cache evict failed for id {}: {}", id, e.getMessage());
        }
    }
}
