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
public class EmailVerificationToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", length = 64, unique = true)
    @JsonIgnore
    private String tokenHash;

    @OneToOne
    @JsonIgnore
    private User user;

    @Enumerated(EnumType.STRING)
    private Purpose purpose;

    private LocalDateTime expiryDate;

    public enum Purpose {
        VERIFY_EMAIL, RESET_PASSWORD
    }
}
