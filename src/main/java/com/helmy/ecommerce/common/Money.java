package com.helmy.ecommerce.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private Money() {
    }

    public static BigDecimal amount(BigDecimal value) {
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() < 0 || rounded.precision() > 19) {
            throw new ConflictException("Monetary amount is outside supported range");
        }
        return rounded;
    }

    public static BigDecimal percentage(BigDecimal base, BigDecimal percent) {
        return amount(base.multiply(percent).movePointLeft(2));
    }
}
