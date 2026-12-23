package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.common.AuditedEntity;

import com.helmy.ecommerce.user.User;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Session extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private User user;

    @Column(name = "refresh_token_hash", length = 64, unique = true)
    @JsonIgnore
    private String refreshTokenHash;

    private String familyId;
    @Column(nullable = false)
    private LocalDateTime startTime;
    @Column(nullable = false)
    private LocalDateTime endTime;
    private LocalDateTime revokedAt;
}
