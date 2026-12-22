package com.helmy.ecommerce.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 255) String description,
        @NotNull @PositiveOrZero Integer stock,
        @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal price,
        @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull Boolean isAvailable,
        @Valid @NotNull CategoryRequest categoryDto) {
    public ProductRequest {
        if (currency == null) {
            currency = "EGP";
        }
    }
}
