package com.helmy.ecommerce.notification;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.Optional;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    @Query(value = """
            SELECT * FROM notification_outbox
            WHERE (status='PENDING' AND next_attempt_at<=:now)
               OR (status='PROCESSING' AND lease_until<=:now)
            ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<NotificationOutbox> nextDue(LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from NotificationOutbox e where e.id=:id")
    Optional<NotificationOutbox> lock(Long id);

    Page<NotificationOutbox> findByStatus(OutboxStatus status,
            Pageable pageable);
}
