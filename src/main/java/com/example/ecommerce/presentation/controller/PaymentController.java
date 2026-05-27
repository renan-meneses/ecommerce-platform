package com.example.ecommerce.presentation.controller;

import com.example.ecommerce.application.dto.PaymentRequest;
import com.example.ecommerce.application.dto.PaymentResponse;
import com.example.ecommerce.application.dto.PaymentWebhookRequest;
import com.example.ecommerce.application.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.processPayment(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(@Valid @RequestBody PaymentWebhookRequest request) {
        paymentService.handlePaymentWebhook(request);
        return ResponseEntity.ok().build();
    }
}
