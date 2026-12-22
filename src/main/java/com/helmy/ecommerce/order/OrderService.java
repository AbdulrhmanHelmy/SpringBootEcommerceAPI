package com.helmy.ecommerce.order;

import com.helmy.ecommerce.cart.Cart;
import com.helmy.ecommerce.cart.CartItem;
import com.helmy.ecommerce.cart.CartService;
import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import com.helmy.ecommerce.payment.Payment;
import com.helmy.ecommerce.payment.PaymentStatus;
import com.helmy.ecommerce.promotion.CouponService;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final CartService carts;
    private final CouponService coupons;
    private final UserService users;
    private final ProductService products;

    public OrderService(OrderRepository orders, CartService carts, CouponService coupons,
                        UserService users, ProductService products) {
        this.orders = orders;
        this.carts = carts;
        this.coupons = coupons;
        this.users = users;
        this.products = products;
    }

    @Transactional
    public OrderResponse checkout(OrderRequest request) {
        User user = users.getCurrentUser();
        Cart cart = carts.getOrCreateCart(user);
        Payment payment = new Payment();
        Order order = new Order();
        payment.setStatus(PaymentStatus.PENDING);
        payment.setUser(user);
        payment.setDate(LocalDateTime.now());
        payment.setOrder(order);
        order.setOrderStatus(OrderStatus.NEW);
        order.setTotalAmount(0.0);
        order.setPayment(payment);
        for (CartItem item : cart.getCartItemList()) {
            Product product = item.getProduct();
            if (product.getStock() < item.getQuantity()) {
                throw new ConflictException("Insufficient product stock");
            }
            products.updateStock(product, item.getQuantity(), false);
            OrderItem orderItem = new OrderItem();
            orderItem.setProduct(product);
            orderItem.setOrder(order);
            orderItem.setQuantity(item.getQuantity());
            orderItem.setPrice(product.getPrice());
            order.getOrderItems().add(orderItem);
            order.setTotalAmount(order.getTotalAmount() + orderItem.getPrice() * orderItem.getQuantity());
        }
        order.setUser(user);
        order.setAddress(request.address());
        order.setPhone1(request.phone1());
        order.setPhone2(request.phone2());
        applyCoupon(order, request.couponCode());
        payment.setAmount(order.getTotalAmount());
        carts.deleteAllProducts(user);
        return OrderResponse.from(orders.saveAndFlush(order));
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        User user = users.getCurrentUser();
        Order order = orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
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
        Order order = getOrderById(id);
        order.setOrderStatus(OrderStatus.CANCELED);
        for (OrderItem item : order.getOrderItems()) {
            products.updateStock(item.getProduct(), item.getQuantity(), true);
        }
        if (order.getCoupon() != null) {
            coupons.cancel(order.getCoupon().getCode());
        }
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.PAID) {
            order.getPayment().setStatus(PaymentStatus.REFUNDED);
            users.addBalance(order.getUser(), order.getTotalAmount());
        }
        orders.save(order);
    }

    @Transactional
    public void deleteOrder(Long id) {
        orders.delete(getOrderById(id));
    }

    @Transactional
    public OrderResponse updateOrder(Long id, OrderUpdateRequest request) {
        Order order = getOrderById(id);
        if (order.getOrderStatus() == OrderStatus.SHIPPED || order.getOrderStatus() == OrderStatus.DELIVERED) {
            throw new ConflictException("Order cannot be updated after shipment");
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
        applyCoupon(order, request.couponCode());
        return OrderResponse.from(orders.save(order));
    }

    private void applyCoupon(Order order, String code) {
        if (code != null && !code.isBlank()) {
            order.setCoupon(coupons.get(code));
            Double discount = coupons.use(order.getTotalAmount(), code);
            order.setTotalAmount(order.getTotalAmount() - discount);
        }
    }
}
