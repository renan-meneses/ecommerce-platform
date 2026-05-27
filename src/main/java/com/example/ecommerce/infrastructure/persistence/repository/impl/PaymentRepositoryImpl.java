package com.example.ecommerce.infrastructure.persistence.repository.impl;

import com.example.ecommerce.domain.model.Payment;
import com.example.ecommerce.domain.repository.PaymentRepository;
import com.example.ecommerce.infrastructure.persistence.mapper.EntityMapper;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataPaymentRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PaymentRepositoryImpl implements PaymentRepository {

    private final SpringDataPaymentRepository springRepository;
    private final EntityMapper mapper;

    public PaymentRepositoryImpl(SpringDataPaymentRepository springRepository, EntityMapper mapper) {
        this.springRepository = springRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Payment> findById(Long id) {
        return springRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByOrderId(Long orderId) {
        return springRepository.findByOrderId(orderId).map(mapper::toDomain);
    }

    @Override
    public Payment save(Payment payment) {
        var entity = mapper.toEntity(payment);
        var saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }
}
