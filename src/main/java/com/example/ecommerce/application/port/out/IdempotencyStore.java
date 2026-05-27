package com.example.ecommerce.application.port.out;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyStore {
    boolean exists(String key);
    boolean tryAcquire(String key, Instant ttl);
    void complete(String key, Object result);
    Optional<Object> getResult(String key);
}
