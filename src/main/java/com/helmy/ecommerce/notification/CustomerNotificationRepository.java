package com.helmy.ecommerce.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;

public interface CustomerNotificationRepository extends JpaRepository<CustomerNotification, Long> {
    Page<CustomerNotification> findByUserId(Long userId, Pageable pageable);
    boolean existsByOutboxId(Long outboxId);
    boolean existsByIdAndUserId(Long id, Long userId);
    long countByUserIdAndReadAtIsNull(Long userId);

    @Modifying
    @Query("update CustomerNotification n set n.readAt=:now, n.updatedAt=:now where n.id=:id and n.userId=:userId and n.readAt is null")
    int markRead(Long id, Long userId, LocalDateTime now);
}
