package com.example.ecommerce.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    private Payment payment;

    @BeforeEach
    void setUp() {
        payment = new Payment(1L, PaymentMethod.CREDIT_CARD, BigDecimal.valueOf(109.97));
    }

    @Test
    void shouldCreatePaymentWithPendingStatus() {
        assertEquals(1L, payment.getOrderId());
        assertEquals(PaymentMethod.CREDIT_CARD, payment.getMethod());
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(BigDecimal.valueOf(109.97), payment.getAmount());
    }

    @Test
    void shouldApprovePayment() {
        boolean result = payment.approve("txn-12345");
        assertTrue(result);
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals("txn-12345", payment.getProviderTransactionId());
    }

    @Test
    void shouldNotApproveAlreadyApprovedPayment() {
        payment.approve("txn-12345");
        boolean result = payment.approve("txn-67890");
        assertFalse(result);
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals("txn-12345", payment.getProviderTransactionId());
    }

    @Test
    void shouldNotApproveDeclinedPayment() {
        payment.decline();
        boolean result = payment.approve("txn-12345");
        assertFalse(result);
    }

    @Test
    void shouldDeclinePayment() {
        boolean result = payment.decline();
        assertTrue(result);
        assertEquals(PaymentStatus.DECLINED, payment.getStatus());
    }

    @Test
    void shouldNotDeclineAlreadyDeclinedPayment() {
        payment.decline();
        boolean result = payment.decline();
        assertFalse(result);
    }

    @Test
    void shouldNotDeclineApprovedPayment() {
        payment.approve("txn-12345");
        boolean result = payment.decline();
        assertFalse(result);
    }

    @Test
    void shouldCancelPendingPayment() {
        boolean result = payment.cancel();
        assertTrue(result);
        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());
    }

    @Test
    void shouldCancelApprovedPayment() {
        payment.approve("txn-12345");
        boolean result = payment.cancel();
        assertTrue(result);
        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());
    }

    @Test
    void shouldNotCancelAlreadyCancelledPayment() {
        payment.cancel();
        boolean result = payment.cancel();
        assertFalse(result);
    }

    @Test
    void shouldNotCancelDeclinedPayment() {
        payment.decline();
        boolean result = payment.cancel();
        assertFalse(result);
    }

    @Test
    void shouldRefundApprovedPayment() {
        payment.approve("txn-12345");
        boolean result = payment.refund();
        assertTrue(result);
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void shouldNotRefundPendingPayment() {
        boolean result = payment.refund();
        assertFalse(result);
    }

    @Test
    void shouldNotRefundAlreadyRefundedPayment() {
        payment.approve("txn-12345");
        payment.refund();
        boolean result = payment.refund();
        assertFalse(result);
    }

    @Test
    void shouldNotRefundDeclinedPayment() {
        payment.decline();
        boolean result = payment.refund();
        assertFalse(result);
    }

    @Test
    void shouldNotRefundCancelledPayment() {
        payment.cancel();
        boolean result = payment.refund();
        assertFalse(result);
    }
}
