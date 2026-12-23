package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.catalog.ProductResponse;
import java.util.List;

public record WishlistResponse(Long id, List<ProductResponse> products) {
    static WishlistResponse from(FavList list) {
        return new WishlistResponse(list.getId(), list.getProducts().stream().map(ProductResponse::from).toList());
    }
}
