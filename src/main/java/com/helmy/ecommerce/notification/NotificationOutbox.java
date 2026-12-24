package com.helmy.ecommerce.notification;

import com.helmy.ecommerce.common.AuditedEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class NotificationOutbox extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long userId;
    @Column(nullable = false)
    private Long orderId;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 40)
    private NotificationType eventType;
    @Column(nullable = false, unique = true, length = 100)
    private String eventKey;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private OutboxStatus status = OutboxStatus.PENDING;
    private int attempts;
    @Column(nullable = false)
    private LocalDateTime nextAttemptAt;
    private LocalDateTime leaseUntil;
    @Column(length = 36)
    private String claimToken;
    @Column(length = 40)
    private String failureCode;
}
