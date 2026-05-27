package com.example.ecommerce.presentation.controller;

import com.example.ecommerce.application.dto.ReviewRequest;
import com.example.ecommerce.application.dto.ReviewResponse;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.application.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserPort currentUserPort;

    public ReviewController(ReviewService reviewService, CurrentUserPort currentUserPort) {
        this.reviewService = reviewService;
        this.currentUserPort = currentUserPort;
    }

    @GetMapping("/api/v1/products/{productId}/reviews")
    public ResponseEntity<List<ReviewResponse>> getProductReviews(@PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.getProductReviews(productId));
    }

    @PostMapping("/api/v1/products/{productId}/reviews")
    public ResponseEntity<ReviewResponse> createReview(@PathVariable Long productId,
                                                       @Valid @RequestBody ReviewRequest request) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(userId, productId, request));
    }

    @PutMapping("/api/v1/reviews/{id}")
    public ResponseEntity<ReviewResponse> updateReview(@PathVariable Long id,
                                                       @Valid @RequestBody ReviewRequest request) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(reviewService.updateReview(userId, id, request));
    }

    @DeleteMapping("/api/v1/reviews/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        Long userId = currentUserPort.getCurrentUserId();
        reviewService.deleteReview(userId, id);
        return ResponseEntity.noContent().build();
    }
}
