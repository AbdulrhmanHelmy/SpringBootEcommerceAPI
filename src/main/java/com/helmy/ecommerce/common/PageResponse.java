package com.helmy.ecommerce.common;

import org.springframework.data.domain.Page;
import java.util.List;

public record PageResponse<T>(List<T> items, int page, int size, int count, long totalElements,
                              int totalPages, boolean first, boolean last, List<SortOrder> sort) {
    public record SortOrder(String property, String direction) {
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        List<SortOrder> sort = page.getSort().stream()
                .map(order -> new SortOrder(order.getProperty(), order.getDirection().name())).toList();
        return new PageResponse<>(List.copyOf(page.getContent()), page.getNumber(), page.getSize(),
                page.getNumberOfElements(), page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast(), sort);
    }
}
