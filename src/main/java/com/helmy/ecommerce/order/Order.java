package com.helmy.ecommerce.order;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;

import com.helmy.ecommerce.common.AuditedEntity;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.promotion.DiscountType;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helmy.ecommerce.promotion.Coupon;
import com.helmy.ecommerce.payment.Payment;
import com.helmy.ecommerce.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@BatchSize(size = 32)
@Setter
@Getter
@Table(name = "orders")
public class Order extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    private User user;

    @OneToMany(mappedBy = "order", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @BatchSize(size = 32)
    private List<OrderItem> orderItems = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    private Coupon coupon;

    private String address;
    @Column(length = 128)
    private String checkoutKey;
    @Column(length = 64)
    private String checkoutFingerprint;
    @Column(length = 100)
    private String trackingNumber;

    private String phone1;

    private String phone2;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal totalAmount = Money.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal discountAmount = Money.ZERO;

    private String couponCodeSnapshot;

    @Enumerated(EnumType.STRING)
    private DiscountType couponDiscountTypeSnapshot;

    @Column(precision = 19, scale = 2)
    private BigDecimal couponDiscountValueSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus orderStatus = OrderStatus.NEW;

    @OneToOne(mappedBy = "order", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
    @JsonIgnore
    private Payment payment;

}
