package com.helmy.ecommerce.payment;
import java.math.BigDecimal;

import java.time.LocalDateTime;

public record PaymentResponse(Long id, Long orderId, BigDecimal amount, String currency, LocalDateTime date,
                              PaymentMethod method, PaymentStatus status, LocalDateTime settledAt, LocalDateTime refundedAt) {
    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrder().getId(),
                payment.getAmount(), payment.getCurrency(), payment.getDate(), payment.getMethod(), payment.getStatus(), payment.getSettledAt(), payment.getRefundedAt());
    }
}
