package com.example.ecommerce.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Cart {

    private Long id;
    private Long userId;
    private List<CartItem> items;
    private CartStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Cart() {
        this.items = new ArrayList<>();
        this.status = CartStatus.ACTIVE;
    }

    public Cart(Long userId) {
        this.userId = userId;
        this.items = new ArrayList<>();
        this.status = CartStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }
    public CartStatus getStatus() { return status; }
    public void setStatus(CartStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public BigDecimal getTotalAmount() {
        return items.stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void addItem(Product product, int quantity) {
        if (status != CartStatus.ACTIVE) {
            throw new IllegalStateException("Cart is not active");
        }
        if (!product.isAvailable()) {
            throw new IllegalArgumentException("Product is not available: " + product.getId());
        }
        CartItem existing = findItemByProductId(product.getId());
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + quantity);
            existing.setUnitPrice(product.getPrice());
        } else {
            items.add(new CartItem(product.getId(), product.getName(), product.getPrice(), quantity));
        }
    }

    public void updateItemQuantity(Long productId, int quantity) {
        if (status != CartStatus.ACTIVE) {
            throw new IllegalStateException("Cart is not active");
        }
        if (quantity <= 0) {
            removeItem(productId);
            return;
        }
        CartItem item = findItemByProductId(productId);
        if (item == null) {
            throw new IllegalArgumentException("Product not in cart: " + productId);
        }
        item.setQuantity(quantity);
    }

    public void removeItem(Long productId) {
        if (status != CartStatus.ACTIVE) {
            throw new IllegalStateException("Cart is not active");
        }
        items.removeIf(item -> item.getProductId().equals(productId));
    }

    public void clear() {
        items.clear();
    }

    public void markCompleted() {
        this.status = CartStatus.COMPLETED;
    }

    public void validateForCheckout() {
        if (status != CartStatus.ACTIVE) {
            throw new IllegalStateException("Cart is not active");
        }
        if (items.isEmpty()) {
            throw new IllegalStateException("Cart is empty");
        }
        for (CartItem item : items) {
            if (item.getQuantity() <= 0) {
                throw new IllegalStateException("Invalid item quantity for product: " + item.getProductId());
            }
        }
    }

    private CartItem findItemByProductId(Long productId) {
        return items.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cart cart)) return false;
        return Objects.equals(id, cart.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}
