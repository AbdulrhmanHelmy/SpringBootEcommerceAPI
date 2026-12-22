package com.helmy.ecommerce.order;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helmy.ecommerce.catalog.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Setter
@Getter
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    private Product product;

    private Double price;

    private int quantity;
    @ManyToOne
    @JsonIgnore
    private Order order;

}
