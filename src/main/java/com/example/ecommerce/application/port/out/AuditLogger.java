package com.example.ecommerce.application.port.out;

public interface AuditLogger {
    void log(String action, String resourceType, Long resourceId, Long userId, String details);
}
