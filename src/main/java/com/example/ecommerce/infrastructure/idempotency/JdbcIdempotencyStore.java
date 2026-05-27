package com.example.ecommerce.infrastructure.idempotency;

import com.example.ecommerce.application.port.out.IdempotencyStore;
import com.example.ecommerce.infrastructure.persistence.entity.IdempotencyKeyEntity;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataIdempotencyKeyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class JdbcIdempotencyStore implements IdempotencyStore {

    private final SpringDataIdempotencyKeyRepository repository;
    private final int ttlHours;

    public JdbcIdempotencyStore(SpringDataIdempotencyKeyRepository repository,
                                @Value("${ecommerce.idempotency.ttl-hours:24}") int ttlHours) {
        this.repository = repository;
        this.ttlHours = ttlHours;
    }

    @Override
    public boolean exists(String key) {
        return repository.existsByIdempotencyKey(key);
    }

    @Override
    public boolean tryAcquire(String key, Instant ttl) {
        if (repository.existsByIdempotencyKey(key)) {
            return false;
        }
        IdempotencyKeyEntity entity = new IdempotencyKeyEntity();
        entity.setIdempotencyKey(key);
        entity.setExpiresAt(ttl != null ? ttl : Instant.now().plusSeconds(ttlHours * 3600L));
        repository.save(entity);
        return true;
    }

    @Override
    public void complete(String key, Object result) {
        repository.findByIdempotencyKey(key).ifPresent(entity -> {
            entity.setResponsePayload(result != null ? result.toString() : null);
            repository.save(entity);
        });
    }

    @Override
    public Optional<Object> getResult(String key) {
        return repository.findByIdempotencyKey(key)
                .map(entity -> entity.getResponsePayload())
                .map(payload -> (Object) payload);
    }
}
