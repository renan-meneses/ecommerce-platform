package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.CheckoutRequest;
import com.example.ecommerce.application.dto.CheckoutResponse;
import com.example.ecommerce.application.dto.OrderResponse;
import com.example.ecommerce.application.dto.OrderTrackingResponse;
import com.example.ecommerce.application.port.out.*;
import com.example.ecommerce.domain.event.OrderCancelledDomainEvent;
import com.example.ecommerce.domain.event.OrderCreatedDomainEvent;
import com.example.ecommerce.domain.exception.*;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.domain.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartService cartService;

    @Mock
    private CurrentUserPort currentUserPort;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private IdempotencyStore idempotencyStore;

    @Mock
    private AuditLogger auditLogger;

    @Captor
    private ArgumentCaptor<Order> orderCaptor;

    @Captor
    private ArgumentCaptor<OrderCreatedDomainEvent> eventCaptor;

    private OrderService orderService;
    private final Long userId = 1L;
    private Cart cart;
    private Product product;
    private CheckoutRequest checkoutRequest;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository, cartService,
                currentUserPort, eventPublisher, idempotencyStore, auditLogger);

        product = new Product("Widget", "A widget", BigDecimal.valueOf(29.99), 10, "GENERAL");
        product.setId(100L);

        cart = new Cart(userId);
        cart.setId(10L);
        cart.addItem(product, 2);

        checkoutRequest = new CheckoutRequest(PaymentMethod.CREDIT_CARD, null);
    }

    @Test
    void shouldCompleteCheckoutFlow() {
        Cart completedCart = new Cart(userId);
        completedCart.setId(10L);
        completedCart.addItem(product, 2);

        when(cartService.getActiveCartEntity(userId)).thenReturn(completedCart);
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            return order;
        });
        when(productRepository.save(any(Product.class))).thenReturn(product);

        CheckoutResponse response = orderService.checkout(userId, checkoutRequest);

        assertNotNull(response);
        assertEquals(1L, response.orderId());
        assertEquals(BigDecimal.valueOf(59.98), response.totalAmount());
        assertNotNull(response.trackingCode());

        verify(orderRepository).save(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertEquals(OrderStatus.PAYMENT_PENDING, savedOrder.getStatus());
        assertEquals(1, savedOrder.getItems().size());
        assertEquals(2, savedOrder.getItems().get(0).getQuantity());
        assertEquals(BigDecimal.valueOf(59.98), savedOrder.getTotalAmount());

        verify(cartService).markCartCompleted(any(Cart.class));
        verify(eventPublisher).publish(any(OrderCreatedDomainEvent.class));
        verify(auditLogger).log(eq("CHECKOUT"), eq("ORDER"), eq(1L), eq(userId), anyString());
    }

    @Test
    void shouldThrowDuplicateCheckoutException() {
        CheckoutRequest requestWithIdempotency = new CheckoutRequest(PaymentMethod.CREDIT_CARD, "dup-key-123");
        when(idempotencyStore.exists("dup-key-123")).thenReturn(true);

        assertThrows(DuplicateCheckoutException.class,
                () -> orderService.checkout(userId, requestWithIdempotency));

        verify(cartService, never()).getActiveCartEntity(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldThrowInsufficientStockDuringCheckout() {
        product.setStockQuantity(1);
        when(cartService.getActiveCartEntity(userId)).thenReturn(cart);
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        assertThrows(InsufficientStockException.class,
                () -> orderService.checkout(userId, checkoutRequest));
    }

    @Test
    void shouldThrowProductNotFoundDuringCheckout() {
        Cart cartWithBadProduct = new Cart(userId);
        Product badProduct = new Product("Bad", "Bad", BigDecimal.ONE, 1, "BAD");
        badProduct.setId(999L);
        cartWithBadProduct.addItem(badProduct, 1);

        when(cartService.getActiveCartEntity(userId)).thenReturn(cartWithBadProduct);
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> orderService.checkout(userId, checkoutRequest));
    }

    @Test
    void shouldCancelOrder() {
        Order order = new Order(userId, List.of(
                new OrderItem(100L, "Widget", 2, BigDecimal.valueOf(29.99))
        ), BigDecimal.valueOf(59.98));
        order.setId(1L);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        orderService.cancelOrder(userId, 1L);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(12, product.getStockQuantity());
        verify(eventPublisher).publish(any(OrderCancelledDomainEvent.class));
        verify(auditLogger).log(eq("CANCEL"), eq("ORDER"), eq(1L), eq(userId), anyString());
    }

    @Test
    void shouldThrowWhenCancellingNonExistentOrder() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(OrderNotFoundException.class, () -> orderService.cancelOrder(userId, 999L));
    }

    @Test
    void shouldThrowWhenCancellingOtherUsersOrder() {
        Order order = new Order(2L, List.of(), BigDecimal.TEN);
        order.setId(1L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> orderService.cancelOrder(userId, 1L));
    }

    @Test
    void shouldThrowWhenCancellingNonCancellableOrder() {
        Order order = new Order(userId, List.of(), BigDecimal.TEN);
        order.setId(1L);
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> orderService.cancelOrder(userId, 1L));
    }

    @Test
    void shouldGetUserOrders() {
        Order order1 = new Order(userId, List.of(), BigDecimal.TEN);
        order1.setId(1L);
        Order order2 = new Order(userId, List.of(), BigDecimal.valueOf(20));
        order2.setId(2L);

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order1, order2));

        List<OrderResponse> orders = orderService.getUserOrders(userId);

        assertEquals(2, orders.size());
        assertEquals(1L, orders.get(0).id());
        assertEquals(2L, orders.get(1).id());
    }

    @Test
    void shouldGetOrderById() {
        Order order = new Order(userId, List.of(), BigDecimal.TEN);
        order.setId(1L);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrderById(userId, 1L);

        assertEquals(1L, response.id());
        assertEquals(userId, response.userId());
    }

    @Test
    void shouldThrowWhenGettingOtherUsersOrder() {
        Order order = new Order(2L, List.of(), BigDecimal.TEN);
        order.setId(1L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class, () -> orderService.getOrderById(userId, 1L));
    }

    @Test
    void shouldGetOrderTracking() {
        Order order = new Order(userId, List.of(), BigDecimal.TEN);
        order.setId(1L);
        order.markPaymentPending();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderTrackingResponse tracking = orderService.getOrderTracking(userId, 1L);

        assertEquals(1L, tracking.orderId());
        assertEquals("PAYMENT_PENDING", tracking.status());
        assertNotNull(tracking.trackingCode());
    }

    @Test
    void shouldThrowOrderNotFound() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(OrderNotFoundException.class,
                () -> orderService.getOrderById(userId, 999L));
    }
}
