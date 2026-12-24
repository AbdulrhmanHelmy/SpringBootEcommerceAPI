package com.helmy.ecommerce.payment;
import java.math.BigDecimal;

import com.helmy.ecommerce.common.AuditedEntity;

import com.helmy.ecommerce.user.User;

import com.helmy.ecommerce.order.Order;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Payment extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private User user;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private Order order;
    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    @Column(nullable = false)
    private LocalDateTime date;
    private LocalDateTime settledAt;
    private LocalDateTime refundedAt;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

}
