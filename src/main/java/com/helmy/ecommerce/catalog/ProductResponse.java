package com.helmy.ecommerce.catalog;
import java.math.BigDecimal;

import java.util.List;

public record ProductResponse(Long id, String name, String description, Integer stock, BigDecimal price,
                              String currency, Boolean isAvailable, CategoryResponse category,
                              List<ImageResponse> images, String sku, String slug) {
    public static ProductResponse from(Product product) {
        List<ImageResponse> images = product.getImages() == null ? List.of()
                : product.getImages().stream().map(ImageResponse::from).toList();
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(), product.getStock(),
                product.getPrice(), product.getCurrency(), product.getIsAvailable(),
                CategoryResponse.from(product.getCategory()), images, product.getSku(), product.getSlug());
    }
}
