package com.helmy.ecommerce.order;

import com.helmy.ecommerce.catalog.ProductResponse;
import com.helmy.ecommerce.promotion.Coupon;
import com.helmy.ecommerce.promotion.DiscountType;
import java.util.List;

public record OrderResponse(Long id, List<Item> orderItems, AppliedCoupon coupon, String address,
                            String phone1, String phone2, Double totalAmount, OrderStatus orderStatus) {
    public record Item(Long id, ProductResponse product, Double price, int quantity) {
    }

    public record AppliedCoupon(String code, DiscountType discountType, Double discountValue) {
    }

    static OrderResponse from(Order order) {
        Coupon coupon = order.getCoupon();
        AppliedCoupon applied = coupon == null ? null
                : new AppliedCoupon(coupon.getCode(), coupon.getDiscountType(), coupon.getDiscountValue());
        return new OrderResponse(order.getId(), order.getOrderItems().stream()
                .map(item -> new Item(item.getId(), ProductResponse.from(item.getProduct()), item.getPrice(), item.getQuantity()))
                .toList(), applied, order.getAddress(), order.getPhone1(), order.getPhone2(),
                order.getTotalAmount(), order.getOrderStatus());
    }
}
