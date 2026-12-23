package com.helmy.ecommerce.order;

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
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.Objects;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final CartService carts;
    private final CouponService coupons;
    private final UserService users;
    private final ProductService products;
    private final EntityManager entityManager;

    public OrderService(OrderRepository orders, CartService carts, CouponService coupons,
                        UserService users, ProductService products, EntityManager entityManager) {
        this.orders = orders;
        this.carts = carts;
        this.coupons = coupons;
        this.users = users;
        this.products = products;
        this.entityManager = entityManager;
    }

    @Transactional
    public OrderResponse checkout(OrderRequest request) {
        Cart cart = carts.getOrCreateCart(users.getCurrentUser());
        User user = cart.getUser();
        if (cart.getCartItemList().isEmpty()) {
            throw new ConflictException("Cart is empty");
        }
        Order order = new Order();
        order.setUser(user);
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
        return OrderResponse.from(orders.saveAndFlush(order));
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

    @Transactional
    public void cancelOrder(Long id) {
        Order order = lockOrder(id);
        if (order.getOrderStatus() == OrderStatus.CANCELED) {
            return;
        }
        if (order.getOrderStatus() == OrderStatus.SHIPPED || order.getOrderStatus() == OrderStatus.DELIVERED) {
            throw new ConflictException("Order cannot be canceled after shipment");
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID
                && !"EGP".equals(order.getCurrency())) {
            throw new ConflictException("Wallet refund requires EGP currency");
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
            users.addBalance(order.getUser(), order.getTotalAmount());
        }
        order.setOrderStatus(OrderStatus.CANCELED);
    }

    @Transactional
    public void deleteOrder(Long id) {
        Order order = lockOrder(id);
        if (order.getPayment() != null || !order.getOrderItems().isEmpty() || order.getCoupon() != null) {
            throw new ConflictException("Historical orders cannot be deleted");
        }
        orders.delete(order);
    }

    @Transactional
    public OrderResponse updateOrder(Long id, OrderUpdateRequest request) {
        Order order = lockOrder(id);
        if (order.getOrderStatus() == OrderStatus.SHIPPED || order.getOrderStatus() == OrderStatus.DELIVERED
                || order.getOrderStatus() == OrderStatus.CANCELED) {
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
        if (request.couponCode() != null && !request.couponCode().isBlank()
                && !request.couponCode().equalsIgnoreCase(Objects.requireNonNullElse(order.getCouponCodeSnapshot(), ""))) {
            if (order.getPayment() == null || order.getPayment().getStatus() != PaymentStatus.PENDING) {
                throw new ConflictException("Coupon cannot be changed after payment processing");
            }
            BigDecimal subtotal = order.getOrderItems().stream()
                    .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                    .reduce(Money.ZERO, BigDecimal::add);
            applyCoupon(order, request.couponCode(), Money.amount(subtotal));
            order.getPayment().setAmount(order.getTotalAmount());
        }
        return OrderResponse.from(order);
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
