package com.helmy.ecommerce.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class AuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long actorId;
    @Column(nullable = false, length = 64)
    private String action;
    @Column(nullable = false, length = 40)
    private String resourceType;
    @Column(nullable = false)
    private Long resourceId;
    @Column(nullable = false)
    private LocalDateTime occurredAt;
}
