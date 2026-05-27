package com.example.ecommerce.infrastructure.cache;

import com.example.ecommerce.domain.model.Cart;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class CartCacheService {

    private static final Logger log = LoggerFactory.getLogger(CartCacheService.class);
    private static final String CART_CACHE_PREFIX = "cart:";
    private static final long CART_TTL_MINUTES = 30;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CartCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void cacheCart(Long userId, Cart cart) {
        try {
            String key = CART_CACHE_PREFIX + userId;
            String value = objectMapper.writeValueAsString(cart);
            redisTemplate.opsForValue().set(key, value, CART_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache cart for user: {}", userId, e);
        }
    }

    public Optional<Cart> getCachedCart(Long userId) {
        try {
            String key = CART_CACHE_PREFIX + userId;
            String value = redisTemplate.opsForValue().get(key);
            if (value != null) {
                return Optional.of(objectMapper.readValue(value, Cart.class));
            }
        } catch (Exception e) {
            log.warn("Failed to get cached cart for user: {}", userId, e);
        }
        return Optional.empty();
    }

    public void evictCart(Long userId) {
        String key = CART_CACHE_PREFIX + userId;
        redisTemplate.delete(key);
    }
}
