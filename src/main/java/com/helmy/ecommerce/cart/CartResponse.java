package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.catalog.ProductResponse;
import com.helmy.ecommerce.common.Money;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record CartResponse(Long id, List<Item> cartItemList, Map<String, BigDecimal> totals) {
    public record Item(Long id, ProductResponse product, Integer quantity, BigDecimal lineTotal) {}

    static CartResponse from(Cart cart) {
        List<Item> items = cart.getCartItemList().stream()
                .map(item -> new Item(item.getId(), ProductResponse.from(item.getProduct()), item.getQuantity(),
                        Money.amount(item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))))
                .toList();
        Map<String, BigDecimal> totals = new TreeMap<>();
        for (Item item : items) {
            totals.merge(item.product().currency(), item.lineTotal(), (left, right) -> Money.amount(left.add(right)));
        }
        return new CartResponse(cart.getId(), items, Map.copyOf(totals));
    }
}
