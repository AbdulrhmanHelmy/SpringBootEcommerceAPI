package com.helmy.ecommerce.notification;

import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import com.helmy.ecommerce.user.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class NotificationService {
    private final CustomerNotificationRepository notifications;
    private final UserService users;

    public NotificationService(CustomerNotificationRepository notifications, UserService users) {
        this.notifications = notifications;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(int page, int size) {
        return PageResponse.from(notifications.findByUserId(users.currentUserId(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))).map(NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notifications.countByUserIdAndReadAtIsNull(users.currentUserId());
    }

    @Transactional
    public void markRead(Long id) {
        Long userId = users.currentUserId();
        if (!notifications.existsByIdAndUserId(id, userId)) {
            throw new ResourceNotFoundException("Notification not found");
        }
        notifications.markRead(id, userId, LocalDateTime.now(ZoneOffset.UTC));
    }
}
