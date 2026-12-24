package com.helmy.ecommerce.notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, Long orderId, NotificationType eventType, String message,
                                   LocalDateTime createdAt, LocalDateTime readAt) {
    static NotificationResponse from(CustomerNotification notification) {
        return new NotificationResponse(notification.getId(), notification.getOrderId(), notification.getEventType(),
                notification.getEventType().message(), notification.getCreatedAt(), notification.getReadAt());
    }
}
