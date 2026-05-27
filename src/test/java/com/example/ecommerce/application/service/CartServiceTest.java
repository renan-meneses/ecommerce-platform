package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.AddCartItemRequest;
import com.example.ecommerce.application.dto.CartResponse;
import com.example.ecommerce.application.dto.UpdateCartItemRequest;
import com.example.ecommerce.domain.exception.CartNotFoundException;
import com.example.ecommerce.domain.exception.ProductNotFoundException;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.CartRepository;
import com.example.ecommerce.domain.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Captor
    private ArgumentCaptor<Cart> cartCaptor;

    private CartService cartService;
    private final Long userId = 1L;
    private Product product;

    @BeforeEach
    void setUp() {
        cartService = new CartService(cartRepository, productRepository);
        product = new Product("Test Product", "Desc", BigDecimal.valueOf(29.99), 10, "GENERAL");
        product.setId(100L);
    }

    @Test
    void shouldGetActiveCartWhenExists() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));

        CartResponse response = cartService.getActiveCart(userId);

        assertEquals(10L, response.id());
        assertEquals(userId, response.userId());
        assertEquals("ACTIVE", response.status());
    }

    @Test
    void shouldCreateNewCartWhenNoActiveCartExists() {
        Cart newCart = new Cart(userId);
        newCart.setId(10L);
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenReturn(newCart);

        CartResponse response = cartService.getActiveCart(userId);

        assertNotNull(response);
        assertEquals(10L, response.id());
        verify(cartRepository).save(cartCaptor.capture());
        assertEquals(userId, cartCaptor.getValue().getUserId());
    }

    @Test
    void shouldAddItemToCart() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        AddCartItemRequest request = new AddCartItemRequest(100L, 3);

        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));
        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        CartResponse response = cartService.addItem(userId, request);

        assertNotNull(response);
        assertEquals(1, response.items().size());
        assertEquals(100L, response.items().getFirst().productId());
        assertEquals(3, response.items().getFirst().quantity());

        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowProductNotFoundWhenAddingNonexistentItem() {
        AddCartItemRequest request = new AddCartItemRequest(999L, 1);

        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(new Cart(userId)));
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> cartService.addItem(userId, request));
    }

    @Test
    void shouldUpdateItemQuantity() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        cart.addItem(product, 2);
        UpdateCartItemRequest request = new UpdateCartItemRequest(5);

        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        CartResponse response = cartService.updateItemQuantity(userId, 100L, request);

        assertEquals(5, response.items().getFirst().quantity());
    }

    @Test
    void shouldThrowCartNotFoundWhenUpdatingWithNoActiveCart() {
        UpdateCartItemRequest request = new UpdateCartItemRequest(3);
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class,
                () -> cartService.updateItemQuantity(userId, 100L, request));
    }

    @Test
    void shouldRemoveItemFromCart() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        cart.addItem(product, 2);

        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        CartResponse response = cartService.removeItem(userId, 100L);

        assertTrue(response.items().isEmpty());
    }

    @Test
    void shouldThrowCartNotFoundWhenRemovingFromNoActiveCart() {
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class,
                () -> cartService.removeItem(userId, 100L));
    }

    @Test
    void shouldClearCart() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        cart.addItem(product, 2);

        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        cartService.clearCart(userId);

        assertTrue(cart.getItems().isEmpty());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowCartNotFoundWhenClearingEmpty() {
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());
        assertThrows(CartNotFoundException.class, () -> cartService.clearCart(userId));
    }

    @Test
    void shouldReturnActiveCartEntity() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.of(cart));

        Cart result = cartService.getActiveCartEntity(userId);
        assertEquals(10L, result.getId());
    }

    @Test
    void shouldCreateNewCartEntityWhenNotFound() {
        Cart newCart = new Cart(userId);
        newCart.setId(10L);
        when(cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenReturn(newCart);

        Cart result = cartService.getActiveCartEntity(userId);
        assertEquals(10L, result.getId());
    }

    @Test
    void shouldMarkCartCompleted() {
        Cart cart = new Cart(userId);
        cart.setId(10L);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        cartService.markCartCompleted(cart);

        assertEquals(CartStatus.COMPLETED, cart.getStatus());
        verify(cartRepository).save(cart);
    }
}
