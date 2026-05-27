package com.example.ecommerce.infrastructure.audit;

import com.example.ecommerce.application.port.out.AuditLogger;
import com.example.ecommerce.infrastructure.persistence.entity.AuditLogEntity;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataAuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
public class DatabaseAuditLogger implements AuditLogger {

    private static final Logger log = LoggerFactory.getLogger(DatabaseAuditLogger.class);
    private final SpringDataAuditLogRepository auditLogRepository;

    public DatabaseAuditLogger(SpringDataAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public void log(String action, String resourceType, Long resourceId, Long userId, String details) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setAction(action);
        entity.setResourceType(resourceType);
        entity.setResourceId(resourceId);
        entity.setUserId(userId);
        entity.setDetails(details);
        entity.setCorrelationId(MDC.get("correlationId"));

        auditLogRepository.save(entity);

        log.info("AUDIT: action={}, resourceType={}, resourceId={}, userId={}, details={}",
                action, resourceType, resourceId, userId, details);
    }
}
