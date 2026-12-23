package com.helmy.ecommerce.promotion;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;

import com.helmy.ecommerce.common.AuditedEntity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@BatchSize(size = 32)
@Getter
@Setter
public class Coupon extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType discountType;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal discountValue;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal minOrderValue;

    @Column(nullable = false)
    private Integer maxUsage;

    @Column(nullable = false)
    private Integer usedCount = 0;

}
