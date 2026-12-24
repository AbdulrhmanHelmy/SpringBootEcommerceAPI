package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.notification.NotificationOutboxService;
import com.helmy.ecommerce.notification.NotificationType;
import com.helmy.ecommerce.order.Order;
import com.helmy.ecommerce.order.OrderService;
import com.helmy.ecommerce.order.OrderStatus;
import com.helmy.ecommerce.user.User;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private final PaymentRepository repository = mock(PaymentRepository.class);
    private final OrderService orders = mock(OrderService.class);
    private final NotificationOutboxService notifications = mock(NotificationOutboxService.class);
    private final AuditService audit = mock(AuditService.class);
    private final PaymentService service = new PaymentService(repository, orders, notifications, audit);

    @Test
    void mismatchedAmountCurrencyAndOrderStatusPreventConfirmation() {
        Order order = order();
        Payment payment = order.getPayment();
        payment.setAmount(new BigDecimal("9.99"));
        assertThatThrownBy(() -> service.confirmDemo(order.getId())).isInstanceOf(ConflictException.class);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("USD");
        assertThatThrownBy(() -> service.confirmDemo(order.getId())).isInstanceOf(ConflictException.class);
        payment.setCurrency("EGP");
        order.setOrderStatus(OrderStatus.PROCESSING);
        assertThatThrownBy(() -> service.confirmDemo(order.getId())).isInstanceOf(ConflictException.class);
        order.setOrderStatus(OrderStatus.NEW);
        payment.setMethod(PaymentMethod.CASH_ON_DELIVERY);
        assertThatThrownBy(() -> service.confirmDemo(order.getId())).isInstanceOf(ConflictException.class);
        payment.setMethod(PaymentMethod.TEST);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        verifyNoInteractions(notifications);
        assertThat(service.confirmDemo(order.getId()).status()).isEqualTo(PaymentStatus.PAID);
        assertThat(service.confirmDemo(order.getId()).status()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getSettledAt()).isNotNull();
        verify(notifications).publish(order.getUser().getId(), order.getId(), NotificationType.PAYMENT_CONFIRMED);
    }

    @Test
    void selectingTheSameMethodDoesNotRecordAnotherAuditAndCannotChangePaidOrder() {
        Order order = order();
        Payment payment = order.getPayment();
        when(repository.save(payment)).thenReturn(payment);
        service.recordTestMethod(order.getId());
        verifyNoInteractions(audit);
        service.selectCod(order.getId());
        service.selectCod(order.getId());
        verify(audit).record("PAYMENT_METHOD_SELECTED", "ORDER", order.getId());
        order.setOrderStatus(OrderStatus.PROCESSING);
        assertThatThrownBy(() -> service.recordTestMethod(order.getId())).isInstanceOf(ConflictException.class);
        order.setOrderStatus(OrderStatus.NEW);
        payment.setStatus(PaymentStatus.PAID);
        assertThatThrownBy(() -> service.recordTestMethod(order.getId())).isInstanceOf(ConflictException.class);
        order.setPayment(null);
        assertThatThrownBy(() -> service.get(order.getId())).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.recordTestMethod(order.getId())).isInstanceOf(ConflictException.class);
    }

    @Test
    void reconciliationDetectsDifferentOwnerOrCurrency() {
        Order order = order();
        assertThat(service.reconcile(order.getId()).consistent()).isTrue();
        order.getPayment().setCurrency("USD");
        assertThat(service.reconcile(order.getId()).consistent()).isFalse();
        order.getPayment().setCurrency("EGP");
        User other = new User();
        other.setId(9L);
        order.getPayment().setUser(other);
        assertThat(service.reconcile(order.getId()).consistent()).isFalse();
    }

    private Order order() {
        User user = new User();
        user.setId(2L);
        Order order = new Order();
        order.setId(1L);
        order.setUser(user);
        order.setCurrency("EGP");
        order.setTotalAmount(new BigDecimal("10.00"));
        Payment payment = new Payment();
        payment.setId(3L);
        payment.setOrder(order);
        payment.setUser(user);
        payment.setCurrency("EGP");
        payment.setAmount(order.getTotalAmount());
        payment.setDate(LocalDateTime.now());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setMethod(PaymentMethod.TEST);
        order.setPayment(payment);
        when(orders.lockOrder(1L)).thenReturn(order);
        when(orders.getOrderById(1L)).thenReturn(order);
        return order;
    }
}
