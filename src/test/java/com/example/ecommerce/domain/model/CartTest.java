package com.example.ecommerce.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CartTest {

    private Cart cart;
    private Product product;
    private Product unavailableProduct;

    @BeforeEach
    void setUp() {
        cart = new Cart(1L);
        product = new Product("Widget", "A widget", BigDecimal.valueOf(29.99), 10, "GENERAL");
        product.setId(100L);
        unavailableProduct = new Product("Broken", "Not available", BigDecimal.valueOf(5.00), 0, "GENERAL");
        unavailableProduct.setId(200L);
        unavailableProduct.setActive(false);
    }

    @Test
    void shouldCreateEmptyActiveCart() {
        assertTrue(cart.getItems().isEmpty());
        assertEquals(CartStatus.ACTIVE, cart.getStatus());
        assertEquals(1L, cart.getUserId());
        assertEquals(BigDecimal.ZERO, cart.getTotalAmount());
    }

    @Test
    void shouldAddItemToCart() {
        cart.addItem(product, 2);
        assertEquals(1, cart.getItems().size());
        CartItem item = cart.getItems().getFirst();
        assertEquals(100L, item.getProductId());
        assertEquals("Widget", item.getProductName());
        assertEquals(BigDecimal.valueOf(29.99), item.getUnitPrice());
        assertEquals(2, item.getQuantity());
    }

    @Test
    void shouldIncreaseQuantityWhenAddingExistingProduct() {
        cart.addItem(product, 2);
        cart.addItem(product, 3);
        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void shouldThrowWhenAddingToNonActiveCart() {
        cart.markCompleted();
        assertThrows(IllegalStateException.class, () -> cart.addItem(product, 1));
    }

    @Test
    void shouldThrowWhenAddingUnavailableProduct() {
        assertThrows(IllegalArgumentException.class,
                () -> cart.addItem(unavailableProduct, 1));
    }

    @Test
    void shouldCalculateTotalAmount() {
        cart.addItem(product, 2);
        Product product2 = new Product("Gadget", "A gadget", BigDecimal.valueOf(49.99), 5, "GENERAL");
        product2.setId(101L);
        cart.addItem(product2, 1);
        assertEquals(BigDecimal.valueOf(109.97), cart.getTotalAmount());
    }

    @Test
    void shouldUpdateItemQuantity() {
        cart.addItem(product, 2);
        cart.updateItemQuantity(100L, 5);
        assertEquals(5, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void shouldRemoveItemWhenQuantitySetToZero() {
        cart.addItem(product, 2);
        cart.updateItemQuantity(100L, 0);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void shouldThrowWhenUpdatingQuantityForNonexistentItem() {
        assertThrows(IllegalArgumentException.class,
                () -> cart.updateItemQuantity(999L, 3));
    }

    @Test
    void shouldThrowWhenUpdatingOnNonActiveCart() {
        cart.markCompleted();
        assertThrows(IllegalStateException.class,
                () -> cart.updateItemQuantity(100L, 3));
    }

    @Test
    void shouldRemoveItem() {
        cart.addItem(product, 2);
        cart.removeItem(100L);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void shouldNotThrowWhenRemovingNonexistentItem() {
        cart.removeItem(999L);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void shouldThrowWhenRemovingFromNonActiveCart() {
        cart.markCompleted();
        assertThrows(IllegalStateException.class, () -> cart.removeItem(100L));
    }

    @Test
    void shouldClearCart() {
        cart.addItem(product, 2);
        Product product2 = new Product("Gadget", "A gadget", BigDecimal.valueOf(19.99), 5, "GENERAL");
        product2.setId(101L);
        cart.addItem(product2, 1);
        cart.clear();
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void shouldMarkCompleted() {
        cart.markCompleted();
        assertEquals(CartStatus.COMPLETED, cart.getStatus());
    }

    @Test
    void shouldValidateForCheckout() {
        cart.addItem(product, 2);
        assertDoesNotThrow(cart::validateForCheckout);
    }

    @Test
    void shouldThrowWhenValidatingEmptyCart() {
        assertThrows(IllegalStateException.class, cart::validateForCheckout);
    }

    @Test
    void shouldThrowWhenValidatingNonActiveCart() {
        cart.markCompleted();
        assertThrows(IllegalStateException.class, cart::validateForCheckout);
    }

    @Test
    void shouldSetQuantityAndThrowOnNegative() {
        CartItem item = new CartItem(100L, "Test", BigDecimal.TEN, 2);
        item.setQuantity(5);
        assertEquals(5, item.getQuantity());
        assertThrows(IllegalArgumentException.class, () -> item.setQuantity(-1));
    }

    @Test
    void shouldCalculateItemSubtotal() {
        CartItem item = new CartItem(100L, "Test", BigDecimal.valueOf(10.00), 3);
        assertEquals(BigDecimal.valueOf(30.00), item.getSubtotal());
    }
}
