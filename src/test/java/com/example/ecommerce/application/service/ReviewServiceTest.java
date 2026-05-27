package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.ReviewRequest;
import com.example.ecommerce.application.dto.ReviewResponse;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.domain.exception.ReviewValidationException;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.domain.repository.ReviewRepository;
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
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AuditLogger auditLogger;

    @Captor
    private ArgumentCaptor<Review> reviewCaptor;

    private ReviewService reviewService;
    private final Long userId = 1L;
    private final Long productId = 100L;
    private final Long orderId = 10L;
    private ReviewRequest reviewRequest;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, orderRepository, auditLogger);
        reviewRequest = new ReviewRequest(5, "Great product!");
    }

    @Test
    void shouldCreateReviewAfterPurchase() {
        OrderItem orderItem = new OrderItem(productId, "Widget", 2, BigDecimal.valueOf(29.99));
        Order order = new Order(userId, List.of(orderItem), BigDecimal.valueOf(59.98));
        order.setId(orderId);
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();

        Review savedReview = new Review(userId, productId, orderId, 5, "Great product!");
        savedReview.setId(100L);

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));
        when(reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, orderId))
                .thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenReturn(savedReview);

        ReviewResponse response = reviewService.createReview(userId, productId, reviewRequest);

        assertEquals(100L, response.id());
        assertEquals(5, response.rating());
        assertEquals("Great product!", response.comment());

        verify(reviewRepository).save(reviewCaptor.capture());
        assertEquals(userId, reviewCaptor.getValue().getUserId());
        assertEquals(productId, reviewCaptor.getValue().getProductId());

        verify(auditLogger).log(eq("CREATE_REVIEW"), eq("REVIEW"), eq(100L), eq(userId), anyString());
    }

    @Test
    void shouldThrowWhenUserHasNotPurchased() {
        when(orderRepository.findByUserId(userId)).thenReturn(List.of());

        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, reviewRequest));
    }

    @Test
    void shouldThrowWhenOrderNotDelivered() {
        OrderItem orderItem = new OrderItem(productId, "Widget", 2, BigDecimal.valueOf(29.99));
        Order order = new Order(userId, List.of(orderItem), BigDecimal.valueOf(59.98));
        order.setId(orderId);

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));

        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, reviewRequest));
    }

    @Test
    void shouldThrowWhenDuplicateReviewExists() {
        OrderItem orderItem = new OrderItem(productId, "Widget", 2, BigDecimal.valueOf(29.99));
        Order order = new Order(userId, List.of(orderItem), BigDecimal.valueOf(59.98));
        order.setId(orderId);
        order.approvePayment();
        order.startProcessing();
        order.ship();
        order.deliver();

        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));
        when(reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, orderId))
                .thenReturn(true);

        assertThrows(ReviewValidationException.class,
                () -> reviewService.createReview(userId, productId, reviewRequest));
    }

    @Test
    void shouldGetProductReviews() {
        Review review1 = new Review(2L, productId, 20L, 4, "Good");
        review1.setId(1L);
        Review review2 = new Review(3L, productId, 30L, 5, "Excellent");
        review2.setId(2L);

        when(reviewRepository.findByProductId(productId)).thenReturn(List.of(review1, review2));

        List<ReviewResponse> reviews = reviewService.getProductReviews(productId);

        assertEquals(2, reviews.size());
        assertEquals(4, reviews.get(0).rating());
        assertEquals(5, reviews.get(1).rating());
    }

    @Test
    void shouldUpdateReview() {
        Review existingReview = new Review(userId, productId, orderId, 3, "Okay");
        existingReview.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(existingReview));
        when(reviewRepository.save(any(Review.class))).thenReturn(existingReview);

        ReviewRequest updateRequest = new ReviewRequest(5, "Excellent!");
        ReviewResponse response = reviewService.updateReview(userId, 1L, updateRequest);

        assertEquals(5, response.rating());
        assertEquals("Excellent!", response.comment());
    }

    @Test
    void shouldThrowWhenUpdatingOtherUsersReview() {
        Review existingReview = new Review(2L, productId, orderId, 3, "Okay");
        existingReview.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(existingReview));

        assertThrows(ReviewValidationException.class,
                () -> reviewService.updateReview(userId, 1L, reviewRequest));
    }

    @Test
    void shouldThrowWhenUpdatingNonExistentReview() {
        when(reviewRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ReviewValidationException.class,
                () -> reviewService.updateReview(userId, 999L, reviewRequest));
    }

    @Test
    void shouldDeleteReview() {
        Review existingReview = new Review(userId, productId, orderId, 4, "Nice");
        existingReview.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(existingReview));

        reviewService.deleteReview(userId, 1L);

        verify(reviewRepository).delete(existingReview);
        verify(auditLogger).log(eq("DELETE_REVIEW"), eq("REVIEW"), eq(1L), eq(userId), anyString());
    }

    @Test
    void shouldThrowWhenDeletingOtherUsersReview() {
        Review existingReview = new Review(2L, productId, orderId, 4, "Nice");
        existingReview.setId(1L);

        when(reviewRepository.findById(1L)).thenReturn(Optional.of(existingReview));

        assertThrows(ReviewValidationException.class,
                () -> reviewService.deleteReview(userId, 1L));
    }
}
