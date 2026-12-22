package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.catalog.ProductResponse;
import java.util.List;

public record CartResponse(Long id, List<Item> cartItemList) {
    public record Item(Long id, ProductResponse product, Integer quantity) {
    }

    static CartResponse from(Cart cart) {
        return new CartResponse(cart.getId(), cart.getCartItemList().stream()
                .map(item -> new Item(item.getId(), ProductResponse.from(item.getProduct()), item.getQuantity()))
                .toList());
    }
}
