package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.AuditedEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class InventoryMovement extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long productId;
    private int quantityDelta;
    private int stockAfter;
    private String reason;
}
