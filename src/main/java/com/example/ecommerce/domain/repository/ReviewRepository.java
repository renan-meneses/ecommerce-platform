package com.example.ecommerce.domain.repository;

import com.example.ecommerce.domain.model.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository {
    Optional<Review> findById(Long id);
    List<Review> findByProductId(Long productId);
    List<Review> findByUserId(Long userId);
    Optional<Review> findByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);
    Review save(Review review);
    void delete(Review review);
    boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);
}
