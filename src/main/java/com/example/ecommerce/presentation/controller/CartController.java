package com.example.ecommerce.presentation.controller;

import com.example.ecommerce.application.dto.AddCartItemRequest;
import com.example.ecommerce.application.dto.CartResponse;
import com.example.ecommerce.application.dto.UpdateCartItemRequest;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.application.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;
    private final CurrentUserPort currentUserPort;

    public CartController(CartService cartService, CurrentUserPort currentUserPort) {
        this.cartService = cartService;
        this.currentUserPort = currentUserPort;
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart() {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(cartService.getActiveCart(userId));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(cartService.addItem(userId, request));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<CartResponse> updateItemQuantity(@PathVariable Long productId,
                                                           @Valid @RequestBody UpdateCartItemRequest request) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(cartService.updateItemQuantity(userId, productId, request));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<CartResponse> removeItem(@PathVariable Long productId) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(cartService.removeItem(userId, productId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart() {
        Long userId = currentUserPort.getCurrentUserId();
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
