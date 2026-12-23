package com.helmy.ecommerce.catalog;
import org.hibernate.annotations.BatchSize;

import com.helmy.ecommerce.common.AuditedEntity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@BatchSize(size = 32)
@Getter
@Setter
public class Category extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String name;
    private String description;

    @OneToMany(mappedBy = "category" ,fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Product> products;
}
