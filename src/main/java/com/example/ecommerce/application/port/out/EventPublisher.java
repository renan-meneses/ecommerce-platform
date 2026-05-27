package com.example.ecommerce.application.port.out;

import com.example.ecommerce.domain.event.DomainEvent;

public interface EventPublisher {
    void publish(DomainEvent event);
}
