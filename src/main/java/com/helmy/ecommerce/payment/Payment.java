package com.helmy.ecommerce.payment;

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
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne

    @JsonIgnore
    private User user;
    @OneToOne
    private Order order;
    private Double amount;

    private LocalDateTime date;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

}
