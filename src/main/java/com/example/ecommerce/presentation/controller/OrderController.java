package com.example.ecommerce.presentation.controller;

import com.example.ecommerce.application.dto.OrderResponse;
import com.example.ecommerce.application.dto.OrderTrackingResponse;
import com.example.ecommerce.application.port.out.CurrentUserPort;
import com.example.ecommerce.application.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final CurrentUserPort currentUserPort;

    public OrderController(OrderService orderService, CurrentUserPort currentUserPort) {
        this.orderService = orderService;
        this.currentUserPort = currentUserPort;
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders() {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(orderService.getUserOrders(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable Long id) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(orderService.getOrderById(userId, id));
    }

    @GetMapping("/{id}/tracking")
    public ResponseEntity<OrderTrackingResponse> trackOrder(@PathVariable Long id) {
        Long userId = currentUserPort.getCurrentUserId();
        return ResponseEntity.ok(orderService.getOrderTracking(userId, id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelOrder(@PathVariable Long id) {
        Long userId = currentUserPort.getCurrentUserId();
        orderService.cancelOrder(userId, id);
        return ResponseEntity.noContent().build();
    }
}
