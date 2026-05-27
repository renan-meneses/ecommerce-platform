package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Order;
import com.example.ecommerce.domain.model.OrderItem;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.infrastructure.persistence.entity.OrderEntity;
import com.example.ecommerce.infrastructure.persistence.entity.OrderItemEntity;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataOrderRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class OrderRepositoryImpl implements OrderRepository {

    private final SpringDataOrderRepository springRepository;
    private final EntityMapper mapper;

    public OrderRepositoryImpl(SpringDataOrderRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Order> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Order> findByUserId(Long userId) {
        return springRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    @Transactional
    public Order save(Order order) {
        OrderEntity entity;
        if (order.getId() != null) {
            entity = springRepository.findById(order.getId())
                    .orElseGet(() -> {
                        OrderEntity newEntity = mapper.toEntity(order);
                        newEntity.setItems(new java.util.ArrayList<>());
                        return newEntity;
                    });
            entity.setUserId(order.getUserId());
            entity.setTotalAmount(order.getTotalAmount());
            entity.setStatus(order.getStatus().name());
            entity.setPaymentStatus(order.getPaymentStatus().name());
            entity.setTrackingCode(order.getTrackingCode());
        } else {
            entity = mapper.toEntity(order);
            entity.setItems(new java.util.ArrayList<>());
        }

        entity.getItems().clear();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                OrderItemEntity itemEntity = mapper.toEntity(item, entity);
                entity.getItems().add(itemEntity);
            }
        }

        OrderEntity saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public boolean existsById(Long id) {
        return springRepository.existsById(id);
    }
}
