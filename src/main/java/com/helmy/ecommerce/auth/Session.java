package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.user.User;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Session {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    private User user;

    @Column(name = "refresh_token_hash", length = 64, unique = true)
    @JsonIgnore
    private String refreshTokenHash;

    private String familyId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime revokedAt;
}
