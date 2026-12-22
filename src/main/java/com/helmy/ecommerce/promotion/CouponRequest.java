package com.helmy.ecommerce.promotion;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String code,
        @NotNull DiscountType discountType,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal discountValue,
        @NotNull @FutureOrPresent LocalDate expiryDate,
        @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal minOrderValue,
        @NotNull @Positive Integer maxUsage) {
}
