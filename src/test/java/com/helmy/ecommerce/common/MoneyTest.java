package com.helmy.ecommerce.common;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;

class MoneyTest {
    @Test
    void roundsToStoragePrecisionAndRejectsInvalidAmounts() {
        assertThat(Money.amount(new BigDecimal("12.345"))).isEqualTo(new BigDecimal("12.35"));
        assertThat(Money.amount(new BigDecimal("0"))).isEqualTo(Money.ZERO);
        assertThat(Money.amount(new BigDecimal("99999999999999999.99"))).isEqualByComparingTo("99999999999999999.99");
        assertThatThrownBy(() -> Money.amount(new BigDecimal("99999999999999999.995"))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> Money.amount(new BigDecimal("-0.001"))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> Money.amount(new BigDecimal("-1.00"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void percentageUsesDecimalArithmeticAtHalfCentBoundary() {
        assertThat(Money.percentage(new BigDecimal("0.35"), new BigDecimal("10"))).isEqualTo(new BigDecimal("0.04"));
        assertThat(Money.percentage(new BigDecimal("19.99"), new BigDecimal("100"))).isEqualTo(new BigDecimal("19.99"));
    }
}
