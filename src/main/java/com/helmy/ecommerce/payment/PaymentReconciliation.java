package com.helmy.ecommerce.payment;

import java.math.BigDecimal;

public record PaymentReconciliation(Long orderId, BigDecimal orderAmount, BigDecimal paymentAmount,
                                    String orderCurrency, String paymentCurrency,
                                    PaymentStatus paymentStatus, boolean consistent) {}
