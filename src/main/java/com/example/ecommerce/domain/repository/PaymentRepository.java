package com.example.ecommerce.domain.repository;

import com.example.ecommerce.domain.model.Payment;

import java.util.Optional;

public interface PaymentRepository {
    Optional<Payment> findById(Long id);
    Optional<Payment> findByOrderId(Long orderId);
    Payment save(Payment payment);
}
