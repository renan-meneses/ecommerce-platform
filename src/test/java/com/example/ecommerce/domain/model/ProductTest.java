package com.example.ecommerce.domain.model;

import com.example.ecommerce.domain.exception.InsufficientStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product("Test Product", "Description",
                BigDecimal.valueOf(99.99), 10, "ELECTRONICS");
    }

    @Test
    void shouldCreateProductSuccessfully() {
        assertEquals("Test Product", product.getName());
        assertEquals("Description", product.getDescription());
        assertEquals(BigDecimal.valueOf(99.99), product.getPrice());
        assertEquals(10, product.getStockQuantity());
        assertEquals("ELECTRONICS", product.getCategory());
        assertTrue(product.isActive());
    }

    @Test
    void shouldBeAvailableWhenActiveAndStockGreaterThanZero() {
        assertTrue(product.isAvailable());
    }

    @Test
    void shouldNotBeAvailableWhenInactive() {
        product.setActive(false);
        assertFalse(product.isAvailable());
    }

    @Test
    void shouldNotBeAvailableWhenStockIsZero() {
        product.setStockQuantity(0);
        assertFalse(product.isAvailable());
    }

    @Test
    void shouldNotBeAvailableWhenStockIsNull() {
        product.setStockQuantity(null);
        assertFalse(product.isAvailable());
    }

    @Test
    void shouldDecrementStockSuccessfully() {
        product.decrementStock(3);
        assertEquals(7, product.getStockQuantity());
    }

    @Test
    void shouldThrowExceptionWhenDecrementingWithInsufficientStock() {
        InsufficientStockException ex = assertThrows(InsufficientStockException.class,
                () -> product.decrementStock(20));
        assertEquals(10, ex.getAvailable());
        assertEquals(20, ex.getRequested());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -5})
    void shouldThrowExceptionWhenDecrementingWithNonPositiveQuantity(int quantity) {
        assertThrows(IllegalArgumentException.class, () -> product.decrementStock(quantity));
    }

    @Test
    void shouldIncrementStockSuccessfully() {
        product.incrementStock(5);
        assertEquals(15, product.getStockQuantity());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -10})
    void shouldThrowExceptionWhenIncrementingWithNonPositiveQuantity(int quantity) {
        assertThrows(IllegalArgumentException.class, () -> product.incrementStock(quantity));
    }

    @Test
    void shouldDeactivateProduct() {
        product.deactivate();
        assertFalse(product.isActive());
    }

    @Test
    void shouldActivateProduct() {
        product.deactivate();
        product.activate();
        assertTrue(product.isActive());
    }

    @Test
    void shouldCompareProductsById() {
        Product other = new Product("Other", "Desc", BigDecimal.TEN, 1, "OTHER");
        other.setId(1L);
        product.setId(1L);
        assertEquals(product, other);
    }

    @Test
    void shouldHaveSameHashCodeForEqualProducts() {
        Product other = new Product("Other", "Desc", BigDecimal.TEN, 1, "OTHER");
        other.setId(42L);
        product.setId(42L);
        assertEquals(product.hashCode(), other.hashCode());
    }
}
