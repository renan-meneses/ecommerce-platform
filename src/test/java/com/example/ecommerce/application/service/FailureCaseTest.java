package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.*;
import com.example.ecommerce.application.port.out.*;
import com.example.ecommerce.domain.exception.*;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FailureCaseTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CurrentUserPort currentUserPort;
    @Mock
    private EventPublisher eventPublisher;
    @Mock
    private IdempotencyStore idempotencyStore;
    @Mock
    private AuditLogger auditLogger;

    private ProductService productService;
    private CartService cartService;
    private OrderService orderService;
    private PaymentService paymentService;
    private ReviewService reviewService;

    private final Long userId = 1L;
    private final Long productId = 100L;
    private final Long orderId = 10L;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, currentUserPort, auditLogger);
        cartService = new CartService(cartRepository, productRepository);
        orderService = new OrderService(orderRepository, productRepository, cartService,
                currentUserPort, eventPublisher, idempotencyStore, auditLogger);
        paymentService = new PaymentService(paymentRepository, orderRepository,
                idempotencyStore, auditLogger);
        reviewService = new ReviewService(reviewRepository, orderRepository, auditLogger);
    }

    @Test
    void shouldThrowInsufficientStockDuringCheckout() {
        Product product = new Product("Widget", "Desc", BigDecimal.TEN, 2, "GEN");
        product.setId(productId);

        Cart cart = new Cart(userId);
        cart.setId(1L);
        cart.addItem(product, 5);

        when(cartService.getActiveCartEntity(userId)).thenReturn(cart);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        CheckoutRequest request = new CheckoutRequest(PaymentMethod.CREDIT_CARD, null);

        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> orderService.checkout(userId, request));

        assertEquals(productId, ex.getProductId());
        assertEquals(2, ex.getAvailable());
        assertEquals(5, ex.getRequested());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldThrowInvalidProductDuringCheckout() {
        Cart cart = new Cart(userId);
        cart.setId(1L);
        Product badProduct = new Product("Ghost", "Desc", BigDecimal.ONE, 1, "GEN");
        badProduct.setId(999L);
        cart.addItem(badProduct, 1);

        when(cartService.getActiveCartEntity(userId)).thenReturn(cart);
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        CheckoutRequest request = new CheckoutRequest(PaymentMethod.CREDIT_CARD, null);

        assertThrows(ProductNotFoundException.class,
                () -> orderService.checkout(userId, request));
    }

    @Test
    void shouldThrowInsufficientStockWhenProductNotAvailable() {
        Product inactiveProduct = new Product("Inactive", "Desc", BigDecimal.TEN, 10, "GEN");
        inactiveProduct.setId(productId);
        inactiveProduct.setActive(false);

        Cart cart = new Cart(userId);
        cart.setId(1L);
        cart.addItem(inactiveProduct, 1);

        when(cartService.getActiveCartEntity(userId)).thenReturn(cart);
        when(productRepository.findById(productId)).thenReturn(Optional.of(inactiveProduct));

        CheckoutRequest request = new CheckoutRequest(PaymentMethod.CREDIT_CARD, null);

        assertThrows(InsufficientStockException.class,
                () -> orderService.checkout(userId, request));
    }

    @Test
    void shouldThrowWhenCancellingOrderAfterPaymentApprovalAndBeforeRefund() {
        Order order = new Order(userId, List.of(
                new OrderItem(productId, "Widget", 1, BigDecimal.TEN)
        ), BigDecimal.TEN);
        order.setId(orderId);
        order.markPaymentPending();
        order.approvePayment();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(productRepository.findById(productId)).thenReturn(Optional.of(
                new Product("Widget", "Desc", BigDecimal.TEN, 5, "GEN")));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        assertDoesNotThrow(() -> orderService.cancelOrder(userId, orderId));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(6, productRepository.findById(productId).get().getStockQuantity());
    }

    @Test
    void shouldThrowWhenCancellingAlreadyShippedOrder() {
        Order order = new Order(userId, List.of(
                new OrderItem(productId, "Widget", 1, BigDecimal.TEN)
        ), BigDecimal.TEN);
        order.setId(orderId);
        order.markPaymentPending();
        order.approvePayment();
        order.startProcessing();
        order.ship();

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class,
                () -> orderService.cancelOrder(userId, orderId));
    }

    @Test
    void shouldThrowWhenReviewingWithoutCompletedPurchase() {
        Order order = new Order(userId, List.of(
                new OrderItem(productId, "Widget", 1, BigDecimal.TEN)
        ), BigDecimal.TEN);
        order.setId(orderId);
        order.markPaymentPending();
        order.approvePayment();

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));

        ReviewRequest request = new ReviewRequest(5, "Great!");
        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, request));
    }

    @Test
    void shouldThrowWhenReviewingWithOnlyDeliveredOrderForDifferentProduct() {
        OrderItem otherItem = new OrderItem(999L, "Other", 1, BigDecimal.TEN);
        Order order = new Order(userId, List.of(otherItem), BigDecimal.TEN);
        order.setId(orderId);
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));

        ReviewRequest request = new ReviewRequest(4, "Nice");
        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, request));
    }

    @Test
    void shouldThrowDuplicateCheckoutWithIdempotencyKey() {
        CheckoutRequest request = new CheckoutRequest(PaymentMethod.PIX, "dup-key-456");
        when(idempotencyStore.exists("dup-key-456")).thenReturn(true);

        DuplicateCheckoutException ex = assertThrows(DuplicateCheckoutException.class,
                () -> orderService.checkout(userId, request));

        assertEquals("dup-key-456", ex.getIdempotencyKey());
    }

    @Test
    void shouldThrowWhenGettingNonExistentProduct() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class,
                () -> productService.findById(999L));
    }

    @Test
    void shouldThrowWhenGettingNonExistentOrder() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(OrderNotFoundException.class,
                () -> orderService.getOrderById(userId, 999L));
    }

    @Test
    void shouldThrowWhenGettingNonExistentPayment() {
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.getPaymentById(999L));
    }

    @Test
    void shouldThrowWhenProcessingPaymentForNonExistentOrder() {
        PaymentRequest request = new PaymentRequest(999L, PaymentMethod.CREDIT_CARD);
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class,
                () -> paymentService.processPayment(request));
    }

    @Test
    void shouldThrowWhenUpdatingReviewNotOwnedByUser() {
        Review review = new Review(2L, productId, orderId, 4, "Good");
        review.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        ReviewRequest request = new ReviewRequest(3, "Updated");
        assertThrows(ReviewValidationException.class,
                () -> reviewService.updateReview(userId, 1L, request));
    }

    @Test
    void shouldThrowWhenDeletingReviewNotOwnedByUser() {
        Review review = new Review(2L, productId, orderId, 4, "Good");
        review.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThrows(ReviewValidationException.class,
                () -> reviewService.deleteReview(userId, 1L));
    }

    @Test
    void shouldThrowWhenGettingOtherUsersOrder() {
        Order order = new Order(2L, List.of(), BigDecimal.TEN);
        order.setId(orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class,
                () -> orderService.getOrderById(userId, orderId));
    }

    @Test
    void shouldThrowWhenGettingOtherUsersOrderTracking() {
        Order order = new Order(2L, List.of(), BigDecimal.TEN);
        order.setId(orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(UnauthorizedException.class,
                () -> orderService.getOrderTracking(userId, orderId));
    }

    @Test
    void shouldHandlePaymentWebhookForNonExistentOrder() {
        PaymentWebhookRequest request = new PaymentWebhookRequest(
                999L, "txn-123", "APPROVED", null);

        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class,
                () -> paymentService.handlePaymentWebhook(request));
    }

    @Test
    void shouldHandlePaymentWebhookForNonExistentPayment() {
        Order order = new Order(userId, List.of(), BigDecimal.TEN);
        order.setId(orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        PaymentWebhookRequest request = new PaymentWebhookRequest(
                orderId, "txn-123", "APPROVED", null);

        assertThrows(PaymentNotFoundException.class,
                () -> paymentService.handlePaymentWebhook(request));
    }

    @Test
    void shouldReturnEarlyWhenIdempotencyKeyExistsInWebhook() {
        PaymentWebhookRequest request = new PaymentWebhookRequest(
                orderId, "txn-123", "APPROVED", "already-processed");

        when(idempotencyStore.exists("already-processed")).thenReturn(true);

        paymentService.handlePaymentWebhook(request);

        verify(orderRepository, never()).findById(anyLong());
    }

    @Test
    void shouldThrowWhenCartNotFound() {
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class,
                () -> cartService.removeItem(userId, productId));
    }

    @Test
    void shouldThrowWhenUserHasNoOrdersForReview() {
        when(orderRepository.findByUserId(userId)).thenReturn(List.of());

        ReviewRequest request = new ReviewRequest(5, "Great!");
        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, request));
    }
}
