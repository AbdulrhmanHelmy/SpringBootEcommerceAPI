package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.notification.NotificationOutboxService;
import com.helmy.ecommerce.notification.NotificationType;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.order.Order;
import com.helmy.ecommerce.order.OrderService;
import com.helmy.ecommerce.order.OrderStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final OrderService orders;
    private final NotificationOutboxService notifications;
    private final AuditService audit;

    public PaymentService(PaymentRepository payments, OrderService orders, NotificationOutboxService notifications, AuditService audit) {
        this.payments = payments;
        this.orders = orders;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(Long orderId) {
        Payment payment = orders.getOrderById(orderId).getPayment();
        if (payment == null) {
            throw new ConflictException("Order has no payment");
        }
        return PaymentResponse.from(payment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse selectCod(Long orderId) {
        return select(orderId, PaymentMethod.CASH_ON_DELIVERY);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse confirmDemo(Long orderId) {
        Order order = orders.lockOrder(orderId);
        return confirm(order, PaymentMethod.TEST);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse collectCod(Long orderId) {
        Order order = orders.lockOrder(orderId);
        return confirm(order, PaymentMethod.CASH_ON_DELIVERY);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PaymentReconciliation reconcile(Long orderId) {
        Order order = orders.getOrderById(orderId);
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new ConflictException("Order has no payment");
        }
        boolean consistent = payment.getAmount().compareTo(order.getTotalAmount()) == 0
                && payment.getCurrency().equals(order.getCurrency())
                && payment.getUser().getId().equals(order.getUser().getId());
        return new PaymentReconciliation(orderId, order.getTotalAmount(), payment.getAmount(),
                order.getCurrency(), payment.getCurrency(), payment.getStatus(), consistent);
    }

    private PaymentResponse confirm(Order order, PaymentMethod method) {
        Payment payment = order.getPayment();
        if (payment == null || payment.getMethod() != method || order.getOrderStatus() == OrderStatus.CANCELED) {
            throw new ConflictException("Payment method is not selected");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING || !method.canConfirm(order.getOrderStatus()) || payment.getAmount().compareTo(order.getTotalAmount()) != 0
                || !payment.getCurrency().equals(order.getCurrency())) {
            throw new ConflictException("Payment cannot be confirmed");
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setSettledAt(LocalDateTime.now(ZoneOffset.UTC));
        notifications.publish(order.getUser().getId(), order.getId(), NotificationType.PAYMENT_CONFIRMED);
        return PaymentResponse.from(payment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaymentResponse recordTestMethod(Long orderId) {
        return select(orderId, PaymentMethod.TEST);
    }

    private PaymentResponse select(Long orderId, PaymentMethod method) {
        Order order = orders.lockOrder(orderId);
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new ConflictException("Order has no payment");
        }
        if (payment.getStatus() != PaymentStatus.PENDING || order.getOrderStatus() == OrderStatus.CANCELED) {
            throw new ConflictException("Order cannot accept payment");
        }
        if (order.getOrderStatus() != OrderStatus.NEW) {
            throw new ConflictException("Payment method cannot change after fulfillment begins");
        }
        if (payment.getMethod() != method) {
            payment.setMethod(method);
            audit.record("PAYMENT_METHOD_SELECTED", "ORDER", orderId);
        }
        return PaymentResponse.from(payments.save(payment));
    }
}
