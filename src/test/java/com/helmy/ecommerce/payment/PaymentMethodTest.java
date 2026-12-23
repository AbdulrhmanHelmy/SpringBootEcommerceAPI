package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.order.OrderStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PaymentMethodTest {
    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void confirmationIsRestrictedToTheMethodAndOrderState(OrderStatus status) {
        assertThat(PaymentMethod.TEST.canConfirm(status)).isEqualTo(status == OrderStatus.NEW);
        assertThat(PaymentMethod.CASH_ON_DELIVERY.canConfirm(status))
                .isEqualTo(status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED);
        assertThat(PaymentMethod.PAYPAL.canConfirm(status)).isFalse();
    }

    @Test
    void refundsRequireAnEligibleMethodAndPhysicalCashConfirmationWhenApplicable() {
        assertThat(PaymentMethod.TEST.canRefund(false)).isTrue();
        assertThat(PaymentMethod.CASH_ON_DELIVERY.canRefund(false)).isFalse();
        assertThat(PaymentMethod.CASH_ON_DELIVERY.canRefund(true)).isTrue();
        assertThat(PaymentMethod.PAYPAL.canRefund(true)).isFalse();
    }
}
