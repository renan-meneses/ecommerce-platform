package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.*;
import com.example.ecommerce.application.port.out.*;
import com.example.ecommerce.domain.event.OrderCancelledDomainEvent;
import com.example.ecommerce.domain.event.OrderCreatedDomainEvent;
import com.example.ecommerce.domain.exception.*;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.domain.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CartService cartService;
    private final CurrentUserPort currentUserPort;
    private final EventPublisher eventPublisher;
    private final IdempotencyStore idempotencyStore;
    private final AuditLogger auditLogger;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        CartService cartService,
                        CurrentUserPort currentUserPort,
                        EventPublisher eventPublisher,
                        IdempotencyStore idempotencyStore,
                        AuditLogger auditLogger) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.cartService = cartService;
        this.currentUserPort = currentUserPort;
        this.eventPublisher = eventPublisher;
        this.idempotencyStore = idempotencyStore;
        this.auditLogger = auditLogger;
    }

    public List<OrderResponse> getUserOrders(Long userId) {
        return orderRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public OrderResponse getOrderById(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!order.isOwnedBy(userId)) {
            throw new UnauthorizedException("Order does not belong to the current user");
        }
        return toResponse(order);
    }

    public OrderTrackingResponse getOrderTracking(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!order.isOwnedBy(userId)) {
            throw new UnauthorizedException("Order does not belong to the current user");
        }
        return new OrderTrackingResponse(order.getId(), order.getStatus().name(),
                order.getPaymentStatus().name(), order.getTrackingCode());
    }

    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest request) {
        String idempotencyKey = request.idempotencyKey();
        if (idempotencyKey != null && idempotencyStore.exists(idempotencyKey)) {
            throw new DuplicateCheckoutException(idempotencyKey);
        }

        Cart cart = cartService.getActiveCartEntity(userId);
        cart.validateForCheckout();

        validateStock(cart);

        List<OrderItem> orderItems = cart.getItems().stream()
                .map(item -> new OrderItem(
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice()))
                .toList();

        BigDecimal totalAmount = cart.getTotalAmount();
        Order order = new Order(userId, orderItems, totalAmount);
        order.markPaymentPending();
        order = orderRepository.save(order);

        reserveStock(cart);

        cartService.markCartCompleted(cart);

        String correlationId = java.util.UUID.randomUUID().toString();
        OrderCreatedDomainEvent event = new OrderCreatedDomainEvent(order, correlationId);
        eventPublisher.publish(event);

        auditLogger.log("CHECKOUT", "ORDER", order.getId(), userId,
                "Checkout completed. Total: " + totalAmount);

        return new CheckoutResponse(order.getId(), order.getStatus().name(),
                order.getTotalAmount(), order.getTrackingCode());
    }

    @Transactional
    public void cancelOrder(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (!order.isOwnedBy(userId)) {
            throw new UnauthorizedException("Order does not belong to the current user");
        }
        if (!order.isCancellable()) {
            throw new IllegalStateException("Order cannot be cancelled in status: " + order.getStatus());
        }
        order.cancel();
        orderRepository.save(order);

        restoreStock(order);

        String correlationId = java.util.UUID.randomUUID().toString();
        OrderCancelledDomainEvent event = new OrderCancelledDomainEvent(
                orderId, userId, "Cancelled by user", correlationId);
        eventPublisher.publish(event);

        auditLogger.log("CANCEL", "ORDER", orderId, userId, "Order cancelled by user");
    }

    private void validateStock(Cart cart) {
        for (CartItem item : cart.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(item.getProductId()));
            if (!product.isAvailable() || product.getStockQuantity() < item.getQuantity()) {
                throw new InsufficientStockException(
                        product.getId(), product.getStockQuantity(), item.getQuantity());
            }
        }
    }

    private void reserveStock(Cart cart) {
        for (CartItem item : cart.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(item.getProductId()));
            product.decrementStock(item.getQuantity());
            productRepository.save(product);
        }
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            productRepository.findById(item.getProductId()).ifPresent(product -> {
                product.incrementStock(item.getQuantity());
                productRepository.save(product);
            });
        }
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                itemResponses,
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getPaymentStatus().name(),
                order.getTrackingCode(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
