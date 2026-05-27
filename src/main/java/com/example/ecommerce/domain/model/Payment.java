package com.example.ecommerce.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class Payment {

    private Long id;
    private Long orderId;
    private PaymentMethod method;
    private PaymentStatus status;
    private String providerTransactionId;
    private BigDecimal amount;
    private Instant createdAt;
    private Instant updatedAt;

    public Payment() {
        this.status = PaymentStatus.PENDING;
    }

    public Payment(Long orderId, PaymentMethod method, BigDecimal amount) {
        this.orderId = orderId;
        this.method = method;
        this.amount = amount;
        this.status = PaymentStatus.PENDING;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public String getProviderTransactionId() { return providerTransactionId; }
    public void setProviderTransactionId(String providerTransactionId) { this.providerTransactionId = providerTransactionId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public boolean approve(String providerTransactionId) {
        if (status != PaymentStatus.PENDING) {
            return false;
        }
        this.status = PaymentStatus.APPROVED;
        this.providerTransactionId = providerTransactionId;
        return true;
    }

    public boolean decline() {
        if (status != PaymentStatus.PENDING) {
            return false;
        }
        this.status = PaymentStatus.DECLINED;
        return true;
    }

    public boolean cancel() {
        if (status != PaymentStatus.PENDING && status != PaymentStatus.APPROVED) {
            return false;
        }
        this.status = PaymentStatus.CANCELLED;
        return true;
    }

    public boolean refund() {
        if (status != PaymentStatus.APPROVED) {
            return false;
        }
        this.status = PaymentStatus.REFUNDED;
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Payment payment)) return false;
        return Objects.equals(id, payment.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}
