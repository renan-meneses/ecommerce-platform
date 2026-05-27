package com.example.ecommerce.infrastructure.persistence.mapper;

import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.infrastructure.persistence.entity.*;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class EntityMapper {

    public User toDomain(UserEntity entity) {
        if (entity == null) return null;
        User user = new User(entity.getAuth0UserId(), entity.getName(), entity.getEmail(),
                UserRole.valueOf(entity.getRole()));
        user.setId(entity.getId());
        user.setCreatedAt(entity.getCreatedAt());
        user.setUpdatedAt(entity.getUpdatedAt());
        return user;
    }

    public UserEntity toEntity(User domain) {
        if (domain == null) return null;
        UserEntity entity = new UserEntity();
        entity.setId(domain.getId());
        entity.setAuth0UserId(domain.getAuth0UserId());
        entity.setName(domain.getName());
        entity.setEmail(domain.getEmail());
        entity.setRole(domain.getRole().name());
        return entity;
    }

    public Product toDomain(ProductEntity entity) {
        if (entity == null) return null;
        Product product = new Product(entity.getName(), entity.getDescription(),
                entity.getPrice(), entity.getStockQuantity(), entity.getCategory());
        product.setId(entity.getId());
        product.setActive(entity.isActive());
        product.setVersion(entity.getVersion());
        product.setCreatedAt(entity.getCreatedAt());
        product.setUpdatedAt(entity.getUpdatedAt());
        return product;
    }

    public ProductEntity toEntity(Product domain) {
        if (domain == null) return null;
        ProductEntity entity = new ProductEntity();
        entity.setId(domain.getId());
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setPrice(domain.getPrice());
        entity.setStockQuantity(domain.getStockQuantity());
        entity.setCategory(domain.getCategory());
        entity.setActive(domain.isActive());
        entity.setVersion(domain.getVersion());
        return entity;
    }

    public Cart toDomain(CartEntity entity) {
        if (entity == null) return null;
        Cart cart = new Cart(entity.getUserId());
        cart.setId(entity.getId());
        cart.setStatus(CartStatus.valueOf(entity.getStatus()));
        cart.setCreatedAt(entity.getCreatedAt());
        cart.setUpdatedAt(entity.getUpdatedAt());
        if (entity.getItems() != null) {
            cart.setItems(entity.getItems().stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList()));
        }
        return cart;
    }

    public CartEntity toEntity(Cart domain) {
        if (domain == null) return null;
        CartEntity entity = new CartEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setStatus(domain.getStatus().name());
        return entity;
    }

    public CartItem toDomain(CartItemEntity entity) {
        if (entity == null) return null;
        CartItem item = new CartItem(entity.getProductId(), entity.getProductName(),
                entity.getUnitPrice(), entity.getQuantity());
        item.setId(entity.getId());
        return item;
    }

    public CartItemEntity toEntity(CartItem domain, CartEntity cart) {
        if (domain == null) return null;
        CartItemEntity entity = new CartItemEntity();
        entity.setId(domain.getId());
        entity.setCart(cart);
        entity.setProductId(domain.getProductId());
        entity.setProductName(domain.getProductName());
        entity.setQuantity(domain.getQuantity());
        entity.setUnitPrice(domain.getUnitPrice());
        return entity;
    }

    public Order toDomain(OrderEntity entity) {
        if (entity == null) return null;
        Order order = new Order();
        order.setId(entity.getId());
        order.setUserId(entity.getUserId());
        order.setTotalAmount(entity.getTotalAmount());
        order.setStatus(OrderStatus.valueOf(entity.getStatus()));
        order.setPaymentStatus(PaymentStatus.valueOf(entity.getPaymentStatus()));
        order.setTrackingCode(entity.getTrackingCode());
        order.setCreatedAt(entity.getCreatedAt());
        order.setUpdatedAt(entity.getUpdatedAt());
        if (entity.getItems() != null) {
            order.setItems(entity.getItems().stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList()));
        }
        return order;
    }

    public OrderEntity toEntity(Order domain) {
        if (domain == null) return null;
        OrderEntity entity = new OrderEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setTotalAmount(domain.getTotalAmount());
        entity.setStatus(domain.getStatus().name());
        entity.setPaymentStatus(domain.getPaymentStatus().name());
        entity.setTrackingCode(domain.getTrackingCode());
        return entity;
    }

    public OrderItem toDomain(OrderItemEntity entity) {
        if (entity == null) return null;
        OrderItem item = new OrderItem(entity.getProductId(), entity.getProductName(),
                entity.getQuantity(), entity.getUnitPrice());
        item.setId(entity.getId());
        return item;
    }

    public OrderItemEntity toEntity(OrderItem domain, OrderEntity order) {
        if (domain == null) return null;
        OrderItemEntity entity = new OrderItemEntity();
        entity.setId(domain.getId());
        entity.setOrder(order);
        entity.setProductId(domain.getProductId());
        entity.setProductName(domain.getProductName());
        entity.setQuantity(domain.getQuantity());
        entity.setUnitPrice(domain.getUnitPrice());
        return entity;
    }

    public Payment toDomain(PaymentEntity entity) {
        if (entity == null) return null;
        Payment payment = new Payment(entity.getOrderId(),
                PaymentMethod.valueOf(entity.getMethod()), entity.getAmount());
        payment.setId(entity.getId());
        payment.setStatus(PaymentStatus.valueOf(entity.getStatus()));
        payment.setProviderTransactionId(entity.getProviderTransactionId());
        payment.setCreatedAt(entity.getCreatedAt());
        payment.setUpdatedAt(entity.getUpdatedAt());
        return payment;
    }

    public PaymentEntity toEntity(Payment domain) {
        if (domain == null) return null;
        PaymentEntity entity = new PaymentEntity();
        entity.setId(domain.getId());
        entity.setOrderId(domain.getOrderId());
        entity.setMethod(domain.getMethod().name());
        entity.setStatus(domain.getStatus().name());
        entity.setProviderTransactionId(domain.getProviderTransactionId());
        entity.setAmount(domain.getAmount());
        return entity;
    }

    public Review toDomain(ReviewEntity entity) {
        if (entity == null) return null;
        Review review = new Review(entity.getUserId(), entity.getProductId(),
                entity.getOrderId(), entity.getRating(), entity.getComment());
        review.setId(entity.getId());
        review.setCreatedAt(entity.getCreatedAt());
        review.setUpdatedAt(entity.getUpdatedAt());
        return review;
    }

    public ReviewEntity toEntity(Review domain) {
        if (domain == null) return null;
        ReviewEntity entity = new ReviewEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setProductId(domain.getProductId());
        entity.setOrderId(domain.getOrderId());
        entity.setRating(domain.getRating());
        entity.setComment(domain.getComment());
        return entity;
    }
}
