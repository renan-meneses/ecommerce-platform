package com.example.ecommerce.infrastructure.payment.factory;

import com.example.ecommerce.domain.model.PaymentMethod;
import com.example.ecommerce.infrastructure.payment.strategy.PaymentStrategy;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentStrategyFactory {

    private final Map<PaymentMethod, PaymentStrategy> strategies;

    public PaymentStrategyFactory(List<PaymentStrategy> strategyList) {
        this.strategies = new EnumMap<>(PaymentMethod.class);
        for (PaymentStrategy strategy : strategyList) {
            this.strategies.put(strategy.getSupportedMethod(), strategy);
        }
    }

    public PaymentStrategy getStrategy(PaymentMethod method) {
        PaymentStrategy strategy = strategies.get(method);
        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported payment method: " + method);
        }
        return strategy;
    }
}
