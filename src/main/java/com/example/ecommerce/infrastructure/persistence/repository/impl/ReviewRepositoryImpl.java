package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Review;
import com.example.ecommerce.domain.repository.ReviewRepository;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataReviewRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ReviewRepositoryImpl implements ReviewRepository {

    private final SpringDataReviewRepository springRepository;
    private final EntityMapper mapper;

    public ReviewRepositoryImpl(SpringDataReviewRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Review> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Review> findByProductId(Long productId) {
        return springRepository.findByProductId(productId).stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    public List<Review> findByUserId(Long userId) {
        return springRepository.findByUserId(userId).stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Review> findByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId) {
        return springRepository.findByUserIdAndProductIdAndOrderId(userId, productId, orderId)
                .map(mapper::toDomain);
    }

    @Override
    public Review save(Review review) {
        var entity = mapper.toEntity(review);
        var saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public void delete(Review review) {
        springRepository.delete(mapper.toEntity(review));
    }

    @Override
    public boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId) {
        return springRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, orderId);
    }
}
