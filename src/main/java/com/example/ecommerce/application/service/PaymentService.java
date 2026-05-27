package com.example.ecommerce.application.service;

import com.example.ecommerce.application.dto.*;
import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.application.port.out.IdempotencyStore;
import com.example.ecommerce.domain.event.DomainEvent;
import com.example.ecommerce.domain.exception.*;
import com.example.ecommerce.domain.model.*;
import com.example.ecommerce.domain.repository.OrderRepository;
import com.example.ecommerce.domain.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final IdempotencyStore idempotencyStore;
    private final AuditLogger auditLogger;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          IdempotencyStore idempotencyStore,
                          AuditLogger auditLogger) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.idempotencyStore = idempotencyStore;
        this.auditLogger = auditLogger;
    }

    public PaymentResponse getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new PaymentNotFoundException(id));
    }

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new OrderNotFoundException(request.orderId()));

        Payment payment = new Payment(order.getId(), request.paymentMethod(), order.getTotalAmount());
        payment = paymentRepository.save(payment);

        auditLogger.log("PAYMENT_REQUEST", "PAYMENT", payment.getId(),
                order.getUserId(), "Payment requested for order " + order.getId());

        return toResponse(payment);
    }

    @Transactional
    public void handlePaymentWebhook(PaymentWebhookRequest request) {
        String idempotencyKey = request.idempotencyKey();
        if (idempotencyKey != null && idempotencyStore.exists(idempotencyKey)) {
            return;
        }

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new OrderNotFoundException(request.orderId()));

        Payment payment = paymentRepository.findByOrderId(order.getId())
                .orElseThrow(() -> new PaymentNotFoundException(null));

        if ("APPROVED".equalsIgnoreCase(request.status())) {
            if (payment.approve(request.providerTransactionId())) {
                order.approvePayment();
            }
        } else if ("DECLINED".equalsIgnoreCase(request.status())) {
            if (payment.decline()) {
                order.declinePayment();
            }
        }

        paymentRepository.save(payment);
        orderRepository.save(order);

        auditLogger.log("PAYMENT_UPDATE", "PAYMENT", payment.getId(),
                order.getUserId(), "Payment " + request.status() + " for order " + order.getId());
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getMethod().name(),
                payment.getStatus().name(),
                payment.getProviderTransactionId(),
                payment.getAmount(),
                payment.getCreatedAt()
        );
    }
}
