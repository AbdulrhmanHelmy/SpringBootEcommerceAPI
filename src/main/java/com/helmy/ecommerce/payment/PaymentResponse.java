package com.helmy.ecommerce.payment;

import java.time.LocalDateTime;

public record PaymentResponse(Long id, Long orderId, Double amount, LocalDateTime date,
                              PaymentMethod method, PaymentStatus status) {
    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrder().getId(),
                payment.getAmount(), payment.getDate(), payment.getMethod(), payment.getStatus());
    }
}
