package com.helmy.ecommerce.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDelivery {
    private final CustomerNotificationRepository notifications;

    public NotificationDelivery(CustomerNotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void deliver(NotificationOutbox event) {
        if (notifications.existsByOutboxId(event.getId())) {
            return;
        }
        CustomerNotification notification = new CustomerNotification();
        notification.setOutboxId(event.getId());
        notification.setUserId(event.getUserId());
        notification.setOrderId(event.getOrderId());
        notification.setEventType(event.getEventType());
        notifications.save(notification);
    }
}
