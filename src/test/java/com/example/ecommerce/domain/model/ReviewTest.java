package com.example.ecommerce.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ReviewTest {

    @Test
    void shouldCreateReviewWithValidRating() {
        Review review = new Review(1L, 100L, 10L, 4, "Great product!");
        assertEquals(1L, review.getUserId());
        assertEquals(100L, review.getProductId());
        assertEquals(10L, review.getOrderId());
        assertEquals(4, review.getRating());
        assertEquals("Great product!", review.getComment());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void shouldAcceptValidRatings(int rating) {
        Review review = new Review(1L, 100L, 10L, rating, "Good");
        assertEquals(rating, review.getRating());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 6, 100})
    void shouldRejectInvalidRatings(int rating) {
        assertThrows(IllegalArgumentException.class,
                () -> new Review(1L, 100L, 10L, rating, "Bad"));
    }

    @Test
    void shouldRejectNullRating() {
        assertThrows(IllegalArgumentException.class,
                () -> new Review(1L, 100L, 10L, null, "Bad"));
    }

    @Test
    void shouldSanitizeXssInComment() {
        String malicious = "<script>alert('xss')</script>Great product!";
        Review review = new Review(1L, 100L, 10L, 5, malicious);
        assertEquals("Great product!", review.getComment());
    }

    @Test
    void shouldSanitizeHtmlTagsInComment() {
        String html = "<b>Nice</b> <i>product</i>";
        Review review = new Review(1L, 100L, 10L, 4, html);
        assertEquals("Nice product", review.getComment());
    }

    @Test
    void shouldHandleNullComment() {
        Review review = new Review(1L, 100L, 10L, 5, null);
        assertNull(review.getComment());
    }

    @Test
    void shouldSanitizeNestedTags() {
        String nested = "<div><span>Test</span></div>";
        Review review = new Review(1L, 100L, 10L, 3, nested);
        assertEquals("Test", review.getComment());
    }

    @Test
    void shouldUpdateReview() {
        Review review = new Review(1L, 100L, 10L, 3, "Okay");
        review.update(5, "Excellent!");
        assertEquals(5, review.getRating());
        assertEquals("Excellent!", review.getComment());
    }

    @Test
    void shouldSanitizeOnUpdate() {
        Review review = new Review(1L, 100L, 10L, 3, "Okay");
        review.update(5, "<script>alert('xss')</script>Excellent!");
        assertEquals("Excellent!", review.getComment());
    }

    @Test
    void shouldThrowOnInvalidUpdateRating() {
        Review review = new Review(1L, 100L, 10L, 3, "Okay");
        assertThrows(IllegalArgumentException.class,
                () -> review.update(0, "Bad"));
    }

    @Test
    void shouldSanitizeCommentViaSetter() {
        Review review = new Review(1L, 100L, 10L, 5, "Fine");
        review.setComment("<script>hack</script>Updated");
        assertEquals("Updated", review.getComment());
    }

    @Test
    void shouldThrowOnInvalidRatingViaSetter() {
        Review review = new Review(1L, 100L, 10L, 5, "Fine");
        assertThrows(IllegalArgumentException.class, () -> review.setRating(7));
    }
}
