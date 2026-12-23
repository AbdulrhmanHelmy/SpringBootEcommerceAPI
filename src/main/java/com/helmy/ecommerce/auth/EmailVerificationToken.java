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
public class EmailVerificationToken extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", length = 64, unique = true)
    @JsonIgnore
    private String tokenHash;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private User user;

    @Enumerated(EnumType.STRING)
    private Purpose purpose;

    @Column(nullable = false)
    private LocalDateTime expiryDate;

    public enum Purpose {
        VERIFY_EMAIL, RESET_PASSWORD
    }
}
