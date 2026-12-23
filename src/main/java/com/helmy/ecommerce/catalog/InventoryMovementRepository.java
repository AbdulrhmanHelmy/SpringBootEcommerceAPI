package com.helmy.ecommerce.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    Page<InventoryMovement> findByProductId(Long productId, Pageable pageable);
    @Query("select coalesce(sum(m.quantityDelta), 0) from InventoryMovement m where m.productId = :productId")
    long total(Long productId);
}
