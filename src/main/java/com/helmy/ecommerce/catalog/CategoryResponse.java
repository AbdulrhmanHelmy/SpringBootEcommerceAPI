package com.helmy.ecommerce.catalog;

public record CategoryResponse(Long id, String name, String description) {
    public static CategoryResponse from(Category category) {
        return category == null ? null : new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
