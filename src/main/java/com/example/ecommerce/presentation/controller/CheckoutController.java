package com.example.ecommerce.presentation.controller;

import com.example.ecommerce.application.dto.CheckoutRequest;
import com.example.ecommerce.application.dto.CheckoutResponse;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.application.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {

    private final OrderService orderService;
    private final CurrentUserPort currentUserPort;

    public CheckoutController(OrderService orderService, CurrentUserPort currentUserPort) {
        this.orderService = orderService;
        this.currentUserPort = currentUserPort;
    }

    @PostMapping
    public ResponseEntity<CheckoutResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.checkout(userId, request));
    }
}
