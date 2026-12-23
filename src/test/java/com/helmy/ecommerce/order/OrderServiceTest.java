package com.helmy.ecommerce.order;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.cart.CartService;
import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import com.helmy.ecommerce.notification.NotificationOutboxService;
import com.helmy.ecommerce.notification.NotificationType;
import com.helmy.ecommerce.payment.Payment;
import com.helmy.ecommerce.payment.PaymentMethod;
import com.helmy.ecommerce.payment.PaymentStatus;
import com.helmy.ecommerce.promotion.Coupon;
import com.helmy.ecommerce.promotion.CouponService;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.access.AccessDeniedException;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private final OrderRepository repository = mock(OrderRepository.class);
    private final CartService carts = mock(CartService.class);
    private final CouponService coupons = mock(CouponService.class);
    private final UserService users = mock(UserService.class);
    private final ProductService products = mock(ProductService.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final NotificationOutboxService notifications = mock(NotificationOutboxService.class);
    private final AuditService audit = mock(AuditService.class);
    private final OrderService service = new OrderService(repository, carts, coupons, users, products, entityManager, notifications, audit);

    @ParameterizedTest
    @MethodSource("stateTransitions")
    void fulfillmentFollowsTheExplicitMatrix(OrderStatus initial, OrderStatus target) {
        Order order = order(initial, PaymentMethod.TEST, PaymentStatus.PAID);
        boolean forward = initial == OrderStatus.NEW && target == OrderStatus.PROCESSING
                || initial == OrderStatus.PROCESSING && target == OrderStatus.SHIPPED
                || initial == OrderStatus.SHIPPED && target == OrderStatus.DELIVERED;
        var request = new OrderTransitionRequest(target, "TRACK-123");
        if (initial == target || forward) {
            assertThat(service.transition(1L, request).orderStatus()).isEqualTo(target);
            if (forward) {
                verify(notifications).publish(2L, 1L, NotificationType.valueOf("ORDER_" + target.name()));
            } else {
                verifyNoInteractions(notifications);
            }
        } else {
            assertThatThrownBy(() -> service.transition(1L, request)).isInstanceOf(ConflictException.class);
            assertThat(order.getOrderStatus()).isEqualTo(initial);
            verifyNoInteractions(notifications);
        }
    }

    @Test
    void fulfillmentRequiresEligiblePaymentTrackingAndCollection() {
        Order order = order(OrderStatus.NEW, PaymentMethod.TEST, PaymentStatus.PENDING);
        assertThatThrownBy(() -> service.transition(1L, new OrderTransitionRequest(OrderStatus.PROCESSING, null)))
                .isInstanceOf(ConflictException.class);
        order.getPayment().setMethod(PaymentMethod.CASH_ON_DELIVERY);
        order.getPayment().setStatus(PaymentStatus.FAILED);
        assertThatThrownBy(() -> service.transition(1L, new OrderTransitionRequest(OrderStatus.PROCESSING, null)))
                .isInstanceOf(ConflictException.class);
        order.getPayment().setStatus(PaymentStatus.PENDING);
        service.transition(1L, new OrderTransitionRequest(OrderStatus.PROCESSING, null));
        assertThatThrownBy(() -> service.transition(1L, new OrderTransitionRequest(OrderStatus.SHIPPED, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.transition(1L, new OrderTransitionRequest(OrderStatus.SHIPPED, " ")))
                .isInstanceOf(IllegalArgumentException.class);
        service.transition(1L, new OrderTransitionRequest(OrderStatus.SHIPPED, "TRACK"));
        assertThatThrownBy(() -> service.transition(1L, new OrderTransitionRequest(OrderStatus.DELIVERED, null)))
                .isInstanceOf(ConflictException.class);
        order.getPayment().setStatus(PaymentStatus.PAID);
        assertThat(service.transition(1L, new OrderTransitionRequest(OrderStatus.DELIVERED, null)).orderStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void cancellationAndReturnRejectShippedAndUnsupportedFinancialStates() {
        Order order = order(OrderStatus.NEW, PaymentMethod.PAYPAL, PaymentStatus.PAID);
        assertThatThrownBy(() -> service.cancelOrder(1L)).isInstanceOf(ConflictException.class);
        for (OrderStatus state : new OrderStatus[]{OrderStatus.SHIPPED, OrderStatus.DELIVERED, OrderStatus.RETURNED}) {
            order.setOrderStatus(state);
            assertThatThrownBy(() -> service.cancelOrder(1L)).isInstanceOf(ConflictException.class);
        }
        order.setOrderStatus(OrderStatus.DELIVERED);
        assertThatThrownBy(() -> service.returnOrder(1L, true)).isInstanceOf(ConflictException.class);
        order.getPayment().setMethod(null);
        assertThatThrownBy(() -> service.returnOrder(1L, true)).isInstanceOf(ConflictException.class);
        order.getPayment().setMethod(PaymentMethod.CASH_ON_DELIVERY);
        order.getPayment().setStatus(PaymentStatus.PENDING);
        assertThatThrownBy(() -> service.returnOrder(1L, true)).isInstanceOf(ConflictException.class);
        order.setPayment(null);
        assertThatThrownBy(() -> service.returnOrder(1L, true)).isInstanceOf(ConflictException.class);
        verifyNoInteractions(notifications, products, coupons);
    }

    @Test
    void onlyAnEmptyLegacyOrderMayBeDeletedAndOwnershipIsEnforced() {
        Order order = order(OrderStatus.NEW, PaymentMethod.TEST, PaymentStatus.PENDING);
        assertThatThrownBy(() -> service.deleteOrder(1L)).isInstanceOf(ConflictException.class);
        order.setPayment(null);
        order.setCoupon(new Coupon());
        assertThatThrownBy(() -> service.deleteOrder(1L)).isInstanceOf(ConflictException.class);
        order.setCoupon(null);
        User other = new User();
        other.setId(3L);
        other.setRole(Role.USER);
        when(users.getCurrentUser()).thenReturn(other);
        assertThatThrownBy(() -> service.deleteOrder(1L)).isInstanceOf(AccessDeniedException.class);
        other.setRole(Role.ADMIN);
        service.deleteOrder(1L);
        verify(repository).delete(order);
        verify(audit).record("ORDER_DELETED", "ORDER", 1L);
        assertThatThrownBy(() -> service.lockOrder(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void addressCanBeEditedOnUnpaidLegacyOrderButCouponRequiresPayment() {
        Order order = order(OrderStatus.NEW, PaymentMethod.TEST, PaymentStatus.PENDING);
        order.setPayment(null);
        var updated = service.updateOrder(1L, new OrderUpdateRequest("New address", "+201111111111", "+201222222222", null));
        assertThat(updated.address()).isEqualTo("New address");
        assertThat(updated.phone2()).isEqualTo("+201222222222");
        assertThat(service.updateOrder(1L, new OrderUpdateRequest(" ", "", "", null)).address()).isEqualTo("New address");
        assertThatThrownBy(() -> service.updateOrder(1L, new OrderUpdateRequest(null, null, null, "SAVE")))
                .isInstanceOf(ConflictException.class);
        order.setOrderStatus(OrderStatus.PROCESSING);
        assertThatThrownBy(() -> service.updateOrder(1L, new OrderUpdateRequest("Other address", null, null, null)))
                .isInstanceOf(ConflictException.class);
    }

    static Stream<Arguments> stateTransitions() {
        return Arrays.stream(OrderStatus.values()).flatMap(initial -> Arrays.stream(OrderStatus.values()).map(target -> Arguments.of(initial, target)));
    }

    private Order order(OrderStatus status, PaymentMethod method, PaymentStatus paymentStatus) {
        User owner = new User();
        owner.setId(2L);
        owner.setRole(Role.USER);
        Order order = new Order();
        order.setId(1L);
        order.setUser(owner);
        order.setOrderStatus(status);
        Payment payment = new Payment();
        payment.setStatus(paymentStatus);
        payment.setMethod(method);
        payment.setOrder(order);
        payment.setUser(owner);
        order.setPayment(payment);
        when(repository.findOwnerId(1L)).thenReturn(Optional.of(2L));
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(users.getCurrentUser()).thenReturn(owner);
        return order;
    }
}
