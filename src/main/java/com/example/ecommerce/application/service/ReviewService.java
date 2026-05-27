package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.ReviewRequest;
import com.example.ecommerce.application.dto.ReviewResponse;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.domain.exception.ReviewValidationException;
import com.example.ecommerce.domain.model.Order;
import com.example.ecommerce.domain.model.OrderStatus;
import com.example.ecommerce.domain.model.Review;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.domain.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final AuditLogger auditLogger;

    public ReviewService(ReviewRepository reviewRepository,
                         OrderRepository orderRepository,
                         AuditLogger auditLogger) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.auditLogger = auditLogger;
    }

    public List<ReviewResponse> getProductReviews(Long productId) {
        return reviewRepository.findByProductId(productId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ReviewResponse createReview(Long userId, Long productId, ReviewRequest request) {
        List<Order> userOrders = orderRepository.findByUserId(userId);
        boolean hasPurchased = userOrders.stream()
                .filter(order -> order.getStatus() == OrderStatus.DELIVERED)
                .anyMatch(order -> order.getItems().stream()
                        .anyMatch(item -> item.getProductId().equals(productId)));

        if (!hasPurchased) {
            throw new ReviewValidationException(
                    "User must purchase the product before reviewing. Only delivered orders qualify.");
        }

        Long orderId = userOrders.stream()
                .filter(order -> order.getStatus() == OrderStatus.DELIVERED)
                .flatMap(order -> order.getItems().stream())
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .map(item -> {
                    for (Order o : userOrders) {
                        if (o.getItems().stream().anyMatch(i -> i.getProductId().equals(productId))) {
                            return o.getId();
                        }
                    }
                    return null;
                })
                .orElseThrow(() -> new ReviewValidationException("Could not determine order for review"));

        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, orderId)) {
            throw new ReviewValidationException("User has already reviewed this product for this order");
        }

        Review review = new Review(userId, productId, orderId, request.rating(), request.comment());
        review = reviewRepository.save(review);

        auditLogger.log("CREATE_REVIEW", "REVIEW", review.getId(), userId,
                "Reviewed product " + productId + " with rating " + request.rating());

        return toResponse(review);
    }

    @Transactional
    public ReviewResponse updateReview(Long userId, Long reviewId, ReviewRequest request) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewValidationException("Review not found"));

        if (!review.getUserId().equals(userId)) {
            throw new ReviewValidationException("User does not own this review");
        }

        review.update(request.rating(), request.comment());
        review = reviewRepository.save(review);

        return toResponse(review);
    }

    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewValidationException("Review not found"));

        if (!review.getUserId().equals(userId)) {
            throw new ReviewValidationException("User does not own this review");
        }

        reviewRepository.delete(review);

        auditLogger.log("DELETE_REVIEW", "REVIEW", reviewId, userId, "Review deleted");
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getUserId(),
                review.getProductId(),
                review.getOrderId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
