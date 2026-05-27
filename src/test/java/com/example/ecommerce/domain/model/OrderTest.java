package com.example.ecommerce.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    private Order order;
    private List<OrderItem> items;

    @BeforeEach
    void setUp() {
        items = List.of(
                new OrderItem(100L, "Widget", 2, BigDecimal.valueOf(29.99)),
                new OrderItem(101L, "Gadget", 1, BigDecimal.valueOf(49.99))
        );
        order = new Order(1L, items, BigDecimal.valueOf(109.97));
    }

    @Test
    void shouldCreateOrderWithInitialStatus() {
        assertEquals(1L, order.getUserId());
        assertEquals(2, order.getItems().size());
        assertEquals(BigDecimal.valueOf(109.97), order.getTotalAmount());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(PaymentStatus.PENDING, order.getPaymentStatus());
        assertNotNull(order.getTrackingCode());
        assertTrue(order.getTrackingCode().startsWith("TRK-"));
    }

    @Test
    void shouldTransitionToPaymentPending() {
        order.markPaymentPending();
        assertEquals(OrderStatus.PAYMENT_PENDING, order.getStatus());
    }

    @Test
    void shouldApprovePayment() {
        order.markPaymentPending();
        order.approvePayment();
        assertEquals(OrderStatus.PAYMENT_APPROVED, order.getStatus());
        assertEquals(PaymentStatus.APPROVED, order.getPaymentStatus());
    }

    @Test
    void shouldDeclinePayment() {
        order.markPaymentPending();
        order.declinePayment();
        assertEquals(OrderStatus.FAILED, order.getStatus());
        assertEquals(PaymentStatus.DECLINED, order.getPaymentStatus());
    }

    @Test
    void shouldStartProcessingAfterPaymentApproval() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        assertEquals(OrderStatus.PROCESSING, order.getStatus());
    }

    @Test
    void shouldThrowWhenProcessingWithoutApprovedPayment() {
        assertThrows(IllegalStateException.class, order::startProcessing);
    }

    @Test
    void shouldShipAfterProcessing() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
    }

    @Test
    void shouldThrowWhenShippingWithoutProcessing() {
        assertThrows(IllegalStateException.class, order::ship);
    }

    @Test
    void shouldDeliverAfterShipping() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void shouldThrowWhenDeliveringWithoutShipping() {
        assertThrows(IllegalStateException.class, order::deliver);
    }

    @Test
    void shouldCancelOrderFromCreatedStatus() {
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void shouldCancelOrderFromPaymentPendingStatus() {
        order.markPaymentPending();
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void shouldCancelOrderFromPaymentApprovedStatus() {
        order.markPaymentPending();
        order.approvePayment();
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void shouldCancelOrderFromProcessingStatus() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void shouldNotCancelOrderAfterShipping() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        assertThrows(IllegalStateException.class, order::cancel);
    }

    @Test
    void shouldNotCancelOrderAfterDelivery() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();
        assertThrows(IllegalStateException.class, order::cancel);
    }

    @Test
    void shouldBeCancellableWhenCreated() {
        assertTrue(order.isCancellable());
    }

    @Test
    void shouldBeCancellableWhenPaymentPending() {
        order.markPaymentPending();
        assertTrue(order.isCancellable());
    }

    @Test
    void shouldBeCancellableWhenPaymentApproved() {
        order.markPaymentPending();
        order.approvePayment();
        assertTrue(order.isCancellable());
    }

    @Test
    void shouldBeCancellableWhenProcessing() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        assertTrue(order.isCancellable());
    }

    @Test
    void shouldNotBeCancellableWhenShipped() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        assertFalse(order.isCancellable());
    }

    @Test
    void shouldNotBeCancellableWhenDelivered() {
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();
        assertFalse(order.isCancellable());
    }

    @Test
    void shouldCheckOwnership() {
        assertTrue(order.isOwnedBy(1L));
        assertFalse(order.isOwnedBy(2L));
    }

    @Test
    void shouldCalculateItemSubtotal() {
        OrderItem item = items.getFirst();
        assertEquals(BigDecimal.valueOf(59.98), item.getSubtotal());
    }
}
