package com.helmy.ecommerce.audit;

import java.time.LocalDateTime;

public record AuditResponse(Long id, Long actorId, String action, String resourceType,
                            Long resourceId, LocalDateTime occurredAt) {
    static AuditResponse from(AuditEntry entry) {
        return new AuditResponse(entry.getId(), entry.getActorId(), entry.getAction(), entry.getResourceType(),
                entry.getResourceId(), entry.getOccurredAt());
    }
}
