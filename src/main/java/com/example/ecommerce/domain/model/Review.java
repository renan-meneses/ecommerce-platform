package com.example.ecommerce.domain.model;

import java.time.Instant;
import java.util.Objects;

public class Review {

    private Long id;
    private Long userId;
    private Long productId;
    private Long orderId;
    private Integer rating;
    private String comment;
    private Instant createdAt;
    private Instant updatedAt;

    public Review() {
    }

    public Review(Long userId, Long productId, Long orderId, Integer rating, String comment) {
        this.userId = userId;
        this.productId = productId;
        this.orderId = orderId;
        setRating(rating);
        this.comment = sanitizeComment(comment);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) {
        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        this.rating = rating;
    }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = sanitizeComment(comment); }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public void update(Integer rating, String comment) {
        setRating(rating);
        this.comment = sanitizeComment(comment);
    }

    private String sanitizeComment(String comment) {
        if (comment == null) return null;
        String result = comment.replaceAll("(?si)<script[^>]*>.*?</script>", "");
        result = result.replaceAll("<[^>]*>", "").trim();
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Review review)) return false;
        return Objects.equals(id, review.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }
}
