package com.helmy.ecommerce.order;
import java.math.BigDecimal;

import com.helmy.ecommerce.common.AuditedEntity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helmy.ecommerce.catalog.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Setter
@Getter
public class OrderItem extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Product product;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false, length = 3)
    private String productCurrency;

    private int quantity;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private Order order;

}
