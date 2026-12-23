package com.helmy.ecommerce.catalog;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;

import com.helmy.ecommerce.common.AuditedEntity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@BatchSize(size = 32)
@Getter
@Setter
public class Product extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true, length = 64)
    private String sku;
    @Column(nullable = false, unique = true, length = 120)
    private String slug;
    private String description;
    @Column(nullable = false)
    private Integer stock;
    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal price;
    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    @Column(nullable = false)
    private Boolean isAvailable;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @OneToMany( fetch = FetchType.LAZY, mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 32)
    private List<Image> images;
}
