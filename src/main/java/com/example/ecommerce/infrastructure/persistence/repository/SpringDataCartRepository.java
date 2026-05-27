package com.example.ecommerce.infrastructure.persistence.repository;

import com.example.ecommerce.infrastructure.persistence.entity.CartEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataCartRepository extends JpaRepository<CartEntity, Long> {
    Optional<CartEntity> findByUserIdAndStatus(Long userId, String status);
}
