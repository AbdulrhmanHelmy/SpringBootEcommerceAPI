package com.helmy.ecommerce.catalog;

import java.time.LocalDateTime;

public record InventoryResponse(Long id, Long productId, int quantityDelta, int stockAfter, String reason, LocalDateTime createdAt) {
    static InventoryResponse from(InventoryMovement movement) {
        return new InventoryResponse(movement.getId(), movement.getProductId(), movement.getQuantityDelta(),
                movement.getStockAfter(), movement.getReason(), movement.getCreatedAt());
    }
    public record Reconciliation(Long productId, int stock, long recordedStock, boolean consistent) {}
}
