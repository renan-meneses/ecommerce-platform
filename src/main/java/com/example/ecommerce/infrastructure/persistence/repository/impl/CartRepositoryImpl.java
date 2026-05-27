package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Cart;
import com.example.ecommerce.domain.model.CartItem;
import com.example.ecommerce.domain.model.CartStatus;
import com.example.ecommerce.domain.repository.CartRepository;
import com.example.ecommerce.infrastructure.persistence.entity.CartEntity;
import com.example.ecommerce.infrastructure.persistence.entity.CartItemEntity;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataCartRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class CartRepositoryImpl implements CartRepository {

    private final SpringDataCartRepository springRepository;
    private final EntityMapper mapper;

    public CartRepositoryImpl(SpringDataCartRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Cart> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Cart> findByUserIdAndStatus(Long userId, CartStatus status) {
        return springRepository.findByUserIdAndStatus(userId, status.name())
                .map(mapper::toDomain);
    }

    @Override
    @Transactional
    public Cart save(Cart cart) {
        CartEntity entity;
        if (cart.getId() != null) {
            entity = springRepository.findById(cart.getId())
                    .orElseGet(() -> {
                        CartEntity newEntity = mapper.toEntity(cart);
                        newEntity.setItems(new java.util.ArrayList<>());
                        return newEntity;
                    });
            entity.setUserId(cart.getUserId());
            entity.setStatus(cart.getStatus().name());
        } else {
            entity = mapper.toEntity(cart);
            entity.setItems(new java.util.ArrayList<>());
        }

        entity.getItems().clear();
        if (cart.getItems() != null) {
            for (CartItem item : cart.getItems()) {
                CartItemEntity itemEntity = mapper.toEntity(item, entity);
                entity.getItems().add(itemEntity);
            }
        }

        CartEntity saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public void delete(Cart cart) {
        springRepository.delete(mapper.toEntity(cart));
    }
}
