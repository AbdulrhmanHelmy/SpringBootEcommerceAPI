package com.helmy.ecommerce.order;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.notification.NotificationOutboxService;
import com.helmy.ecommerce.notification.NotificationType;
import com.helmy.ecommerce.cart.Cart;
import com.helmy.ecommerce.cart.CartItem;
import com.helmy.ecommerce.cart.CartService;
import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import com.helmy.ecommerce.payment.Payment;
import com.helmy.ecommerce.payment.PaymentMethod;
import com.helmy.ecommerce.payment.PaymentStatus;
import com.helmy.ecommerce.promotion.Coupon;
import com.helmy.ecommerce.promotion.CouponService;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Objects;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final CartService carts;
    private final CouponService coupons;
    private final UserService users;
    private final ProductService products;
    private final EntityManager entityManager;
    private final NotificationOutboxService notifications;
    private final AuditService audit;

    public OrderService(OrderRepository orders, CartService carts, CouponService coupons,
                        UserService users, ProductService products, EntityManager entityManager,
                        NotificationOutboxService notifications, AuditService audit) {
        this.orders = orders;
        this.carts = carts;
        this.coupons = coupons;
        this.users = users;
        this.products = products;
        this.entityManager = entityManager;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse checkout(OrderRequest request, String key) {
        Cart cart = carts.getOrCreateCart(users.getCurrentUser());
        User user = cart.getUser();
        String fingerprint = key == null ? null : fingerprint(request);
        if (key != null) {
            var existing = orders.findByUserIdAndCheckoutKey(user.getId(), key);
            if (existing.isPresent()) {
                if (!fingerprint.equals(existing.get().getCheckoutFingerprint())) {
                    throw new ConflictException("Idempotency key is already used for another request");
                }
                return OrderResponse.from(existing.get());
            }
        }
        if (cart.getCartItemList().isEmpty()) {
            throw new ConflictException("Cart is empty");
        }
        Order order = new Order();
        order.setUser(user);
        order.setCheckoutKey(key);
        order.setCheckoutFingerprint(fingerprint);
        order.setAddress(request.address());
        order.setPhone1(request.phone1());
        order.setPhone2(request.phone2());
        String currency = null;
        BigDecimal subtotal = Money.ZERO;
        for (CartItem item : cart.getCartItemList().stream()
                .sorted(Comparator.comparing(line -> line.getProduct().getId())).toList()) {
            Product product = products.lockProduct(item.getProduct().getId());
            if (!Boolean.TRUE.equals(product.getIsAvailable()) || product.getStock() < item.getQuantity()) {
                throw new ConflictException("Insufficient or unavailable product stock");
            }
            if (currency != null && !currency.equals(product.getCurrency())) {
                throw new ConflictException("An order requires a single currency");
            }
            currency = product.getCurrency();
            products.updateStock(product, item.getQuantity(), false);
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setOrder(order);
            orderItem.setQuantity(item.getQuantity());
            orderItem.setPrice(product.getPrice());
            orderItem.setProductName(product.getName());
            orderItem.setProductCurrency(product.getCurrency());
            order.getOrderItems().add(orderItem);
            subtotal = Money.amount(subtotal.add(orderItem.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity()))));
        }
        order.setCurrency(currency);
        order.setTotalAmount(subtotal);
        applyCoupon(order, request.couponCode(), subtotal);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PENDING);
        payment.setUser(user);
        payment.setDate(LocalDateTime.now(ZoneOffset.UTC));
        payment.setOrder(order);
        payment.setCurrency(currency);
        payment.setAmount(order.getTotalAmount());
        order.setPayment(payment);
        carts.deleteAllProducts(user);
        orders.saveAndFlush(order);
        notifications.publish(user.getId(), order.getId(), NotificationType.ORDER_CREATED);
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        Order order = orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        authorize(order.getUser().getId());
        return order;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Order lockOrder(Long id) {
        Long ownerId = orders.findOwnerId(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        authorize(ownerId);
        users.lockUser(ownerId);
        Order order = orders.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        entityManager.refresh(order, LockModeType.PESSIMISTIC_WRITE);
        authorize(order.getUser().getId());
        return order;
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(getOrderById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAllOrders(int page, int size) {
        return PageResponse.from(orders.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(OrderResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> history(int page, int size) {
        return PageResponse.from(orders.findByUserId(users.currentUserId(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))).map(OrderResponse::from));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse transition(Long id, OrderTransitionRequest request) {
        Order order = lockOrder(id);
        OrderStatus current = order.getOrderStatus();
        if (current == request.status()) {
            return OrderResponse.from(order);
        }
        boolean allowed = switch (current) {
            case NEW -> request.status() == OrderStatus.PROCESSING;
            case PROCESSING -> request.status() == OrderStatus.SHIPPED;
            case SHIPPED -> request.status() == OrderStatus.DELIVERED;
            default -> false;
        };
        if (!allowed) {
            throw new ConflictException("Invalid order status transition");
        }
        Payment payment = order.getPayment();
        if (payment == null || (payment.getStatus() != PaymentStatus.PAID
                && !(payment.getMethod() == PaymentMethod.CASH_ON_DELIVERY && payment.getStatus() == PaymentStatus.PENDING))) {
            throw new ConflictException("Payment is not ready for fulfillment");
        }
        if (request.status() == OrderStatus.SHIPPED) {
            if (request.trackingNumber() == null || request.trackingNumber().isBlank()) {
                throw new IllegalArgumentException("Tracking number required");
            }
            order.setTrackingNumber(request.trackingNumber());
        }
        if (request.status() == OrderStatus.DELIVERED && payment.getStatus() != PaymentStatus.PAID) {
            throw new ConflictException("Payment must be collected before delivery");
        }
        order.setOrderStatus(request.status());
        notifications.publish(order.getUser().getId(), id, NotificationType.valueOf("ORDER_" + request.status().name()));
        return OrderResponse.from(order);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelOrder(Long id) {
        Order order = lockOrder(id);
        if (order.getOrderStatus() == OrderStatus.CANCELED) {
            return;
        }
        if (order.getOrderStatus() == OrderStatus.SHIPPED || order.getOrderStatus() == OrderStatus.DELIVERED || order.getOrderStatus() == OrderStatus.RETURNED) {
            throw new ConflictException("Order cannot be canceled after shipment");
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID
                && order.getPayment().getMethod() != PaymentMethod.TEST) {
            throw new ConflictException("Paid external orders require provider reconciliation");
        }
        for (OrderItem item : order.getOrderItems().stream()
                .sorted(Comparator.comparing(line -> line.getProduct().getId())).toList()) {
            Product product = products.lockProduct(item.getProduct().getId());
            products.updateStock(product, item.getQuantity(), true);
        }
        if (order.getCoupon() != null) {
            coupons.release(order.getCoupon().getId());
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID) {
            order.getPayment().setStatus(PaymentStatus.REFUNDED);
            order.getPayment().setRefundedAt(LocalDateTime.now(ZoneOffset.UTC));
            notifications.publish(order.getUser().getId(), id, NotificationType.PAYMENT_REFUNDED);
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PENDING) {
            order.getPayment().setStatus(PaymentStatus.FAILED);
        }
        order.setOrderStatus(OrderStatus.CANCELED);
        notifications.publish(order.getUser().getId(), id, NotificationType.ORDER_CANCELED);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse returnOrder(Long id, boolean cashRefundConfirmed) {
        Order order = lockOrder(id);
        if (order.getOrderStatus() == OrderStatus.RETURNED) {
            return OrderResponse.from(order);
        }
        if (order.getOrderStatus() != OrderStatus.DELIVERED || order.getPayment() == null
                || order.getPayment().getStatus() != PaymentStatus.PAID || order.getPayment().getMethod() == null
                || !order.getPayment().getMethod().canRefund(cashRefundConfirmed)) {
            throw new ConflictException("Delivered order and confirmed refund are required");
        }
        for (OrderItem item : order.getOrderItems().stream()
                .sorted(Comparator.comparing(line -> line.getProduct().getId())).toList()) {
            Product product = products.lockProduct(item.getProduct().getId());
            products.updateStock(product, item.getQuantity(), true);
        }
        order.getPayment().setStatus(PaymentStatus.REFUNDED);
        order.getPayment().setRefundedAt(LocalDateTime.now(ZoneOffset.UTC));
        order.setOrderStatus(OrderStatus.RETURNED);
        notifications.publish(order.getUser().getId(), id, NotificationType.PAYMENT_REFUNDED);
        notifications.publish(order.getUser().getId(), id, NotificationType.ORDER_RETURNED);
        return OrderResponse.from(order);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteOrder(Long id) {
        Order order = lockOrder(id);
        if (order.getPayment() != null || !order.getOrderItems().isEmpty() || order.getCoupon() != null) {
            throw new ConflictException("Historical orders cannot be deleted");
        }
        orders.delete(order);
        audit.record("ORDER_DELETED", "ORDER", id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse updateOrder(Long id, OrderUpdateRequest request) {
        Order order = lockOrder(id);
        if (order.getOrderStatus() != OrderStatus.NEW || (order.getPayment() != null && order.getPayment().getStatus() != PaymentStatus.PENDING)) {
            throw new ConflictException("Order cannot be updated in its current state");
        }
        if (request.address() != null && !request.address().isBlank()) {
            order.setAddress(request.address());
        }
        if (request.phone1() != null && !request.phone1().isBlank()) {
            order.setPhone1(request.phone1());
        }
        if (request.phone2() != null && !request.phone2().isBlank()) {
            order.setPhone2(request.phone2());
        }
        if (request.couponCode() != null
                && !request.couponCode().equalsIgnoreCase(Objects.requireNonNullElse(order.getCouponCodeSnapshot(), ""))) {
            if (order.getPayment() == null || order.getPayment().getStatus() != PaymentStatus.PENDING) {
                throw new ConflictException("Coupon cannot be changed after payment processing");
            }
            BigDecimal subtotal = order.getOrderItems().stream()
                    .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                    .reduce(Money.ZERO, BigDecimal::add);
            if (request.couponCode().isBlank()) {
                if (order.getCoupon() != null) {
                    coupons.release(order.getCoupon().getId());
                }
                order.setCoupon(null);
                order.setCouponCodeSnapshot(null);
                order.setCouponDiscountTypeSnapshot(null);
                order.setCouponDiscountValueSnapshot(null);
                order.setDiscountAmount(Money.ZERO);
                order.setTotalAmount(Money.amount(subtotal));
            } else {
                applyCoupon(order, request.couponCode(), Money.amount(subtotal));
            }
            order.getPayment().setAmount(order.getTotalAmount());
        }
        audit.record("ORDER_UPDATED", "ORDER", id);
        return OrderResponse.from(order);
    }

    private String fingerprint(OrderRequest request) {
        StringBuilder input = new StringBuilder();
        for (String value : new String[]{request.address(), request.phone1(), request.phone2(), request.couponCode()}) {
            input.append(value == null ? -1 : value.length()).append(':');
            if (value != null) {
                input.append(value);
            }
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(input.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void authorize(Long ownerId) {
        User current = users.getCurrentUser();
        if (!ownerId.equals(current.getId()) && current.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void applyCoupon(Order order, String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            return;
        }
        Long previousId = order.getCoupon() == null ? null : order.getCoupon().getId();
        coupons.replace(previousId, code, subtotal).ifPresent(applied -> {
            Coupon coupon = applied.coupon();
            order.setCoupon(coupon);
            order.setCouponCodeSnapshot(coupon.getCode());
            order.setCouponDiscountTypeSnapshot(coupon.getDiscountType());
            order.setCouponDiscountValueSnapshot(coupon.getDiscountValue());
            order.setDiscountAmount(applied.discount());
            order.setTotalAmount(Money.amount(subtotal.subtract(applied.discount())));
        });
    }
}
