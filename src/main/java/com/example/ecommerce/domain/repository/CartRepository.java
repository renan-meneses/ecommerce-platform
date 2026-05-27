package com.example.ecommerce.domain.repository;

import com.example.ecommerce.domain.model.Cart;
import com.example.ecommerce.domain.model.CartStatus;

import java.util.Optional;

public interface CartRepository {
    Optional<Cart> findById(Long id);
    Optional<Cart> findByUserIdAndStatus(Long userId, CartStatus status);
    Cart save(Cart cart);
    void delete(Cart cart);
}
