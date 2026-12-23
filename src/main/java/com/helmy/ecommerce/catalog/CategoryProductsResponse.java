package com.helmy.ecommerce.catalog;

import com.helmy.ecommerce.common.PageResponse;

public record CategoryProductsResponse(CategoryResponse category, PageResponse<ProductResponse> products) {
}
