package com.helmy.ecommerce.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationWorker {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationWorker.class);
    private final NotificationOutboxService outbox;

    public NotificationWorker(NotificationOutboxService outbox) {
        this.outbox = outbox;
    }

    @Scheduled(fixedDelayString = "${ecommerce.jobs.notifications-delay-ms:5000}")
    public void dispatch() {
        for (int index = 0; index < 50; index++) {
            var claim = outbox.claim();
            if (claim.isEmpty()) {
                return;
            }
            try {
                outbox.deliver(claim.get());
            } catch (RuntimeException exception) {
                LOG.warn("Notification delivery failed for event {}", claim.get().id());
                outbox.failed(claim.get());
            }
        }
    }
}
