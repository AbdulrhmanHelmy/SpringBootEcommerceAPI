package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.order.Order;
import com.helmy.ecommerce.order.OrderStatus;
import com.helmy.ecommerce.order.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final OrderService orders;

    public PaymentService(PaymentRepository payments, OrderService orders) {
        this.payments = payments;
        this.orders = orders;
    }

    @Transactional
    public PaymentResponse recordTestMethod(Long orderId) {
        Order order = orders.lockOrder(orderId);
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new ConflictException("Order has no payment");
        }
        if (payment.getStatus() != PaymentStatus.PENDING || order.getOrderStatus() == OrderStatus.CANCELED) {
            throw new ConflictException("Order cannot accept payment");
        }
        payment.setMethod(PaymentMethod.TEST);
        return PaymentResponse.from(payments.save(payment));
    }
}
