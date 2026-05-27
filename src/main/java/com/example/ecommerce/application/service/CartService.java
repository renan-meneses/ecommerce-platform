package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.AddCartItemRequest;
import com.example.ecommerce.application.dto.CartItemResponse;
import com.example.ecommerce.application.dto.CartResponse;
import com.example.ecommerce.application.dto.UpdateCartItemRequest;
import com.example.ecommerce.domain.exception.CartNotFoundException;
import com.example.ecommerce.domain.exception.ProductNotFoundException;
import com.example.ecommerce.domain.model.Cart;
import com.example.ecommerce.domain.model.CartItem;
import com.example.ecommerce.domain.model.CartStatus;
import com.example.ecommerce.domain.model.Product;
import com.example.ecommerce.domain.repository.CartRepository;
import com.example.ecommerce.domain.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
    }

    public CartResponse getActiveCart(Long userId) {
        Cart cart = cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .orElseGet(() -> createNewCart(userId));
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateActiveCart(userId);
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ProductNotFoundException(request.productId()));

        cart.addItem(product, request.quantity());
        cart = cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long productId, UpdateCartItemRequest request) {
        Cart cart = getActiveCartOrThrow(userId);
        cart.updateItemQuantity(productId, request.quantity());
        cart = cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getActiveCartOrThrow(userId);
        cart.removeItem(productId);
        cart = cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = getActiveCartOrThrow(userId);
        cart.clear();
        cartRepository.save(cart);
    }

    public Cart getActiveCartEntity(Long userId) {
        return cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .orElseGet(() -> createNewCart(userId));
    }

    @Transactional
    public void markCartCompleted(Cart cart) {
        cart.markCompleted();
        cartRepository.save(cart);
    }

    private Cart getOrCreateActiveCart(Long userId) {
        return cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .orElseGet(() -> createNewCart(userId));
    }

    private Cart getActiveCartOrThrow(Long userId) {
        return cartRepository.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .orElseThrow(() -> new CartNotFoundException(userId));
    }

    private Cart createNewCart(Long userId) {
        Cart cart = new Cart(userId);
        return cartRepository.save(cart);
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> new CartItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()))
                .toList();

        return new CartResponse(
                cart.getId(),
                cart.getUserId(),
                itemResponses,
                cart.getStatus().name(),
                cart.getTotalAmount(),
                cart.getCreatedAt(),
                cart.getUpdatedAt()
        );
    }
}
