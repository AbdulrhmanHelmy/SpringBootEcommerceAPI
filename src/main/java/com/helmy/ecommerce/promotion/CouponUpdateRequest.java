package com.helmy.ecommerce.promotion;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponUpdateRequest(
        @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String code,
        DiscountType discountType,
        @Positive @Digits(integer = 12, fraction = 2) BigDecimal discountValue,
        @FutureOrPresent LocalDate expiryDate,
        @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal minOrderValue,
        @Positive Integer maxUsage) {
}
