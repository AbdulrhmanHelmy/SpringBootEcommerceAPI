package com.helmy.ecommerce.notification;

import java.time.LocalDateTime;

public record OutboxResponse(Long id, Long orderId, NotificationType eventType, OutboxStatus status,
                             int attempts, LocalDateTime nextAttemptAt, String failureCode) {
    static OutboxResponse from(NotificationOutbox event) {
        return new OutboxResponse(event.getId(), event.getOrderId(), event.getEventType(), event.getStatus(),
                event.getAttempts(), event.getNextAttemptAt(), event.getFailureCode());
    }
}
