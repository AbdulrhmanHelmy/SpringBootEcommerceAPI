package com.helmy.ecommerce.order;

import com.helmy.ecommerce.catalog.ProductResponse;
import com.helmy.ecommerce.promotion.DiscountType;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(Long id, List<Item> orderItems, AppliedCoupon coupon, String address,
                            String phone1, String phone2, BigDecimal totalAmount, String currency,
                            BigDecimal discountAmount, OrderStatus orderStatus, String trackingNumber) {
    public record Item(Long id, ProductResponse product, BigDecimal price, int quantity,
                       String productName, String productCurrency) {
    }

    public record AppliedCoupon(String code, DiscountType discountType, BigDecimal discountValue) {
    }

    static OrderResponse from(Order order) {
        AppliedCoupon applied = order.getCouponCodeSnapshot() == null ? null
                : new AppliedCoupon(order.getCouponCodeSnapshot(), order.getCouponDiscountTypeSnapshot(),
                order.getCouponDiscountValueSnapshot());
        return new OrderResponse(order.getId(), order.getOrderItems().stream()
                .map(item -> new Item(item.getId(), ProductResponse.from(item.getProduct()), item.getPrice(),
                        item.getQuantity(), item.getProductName(), item.getProductCurrency()))
                .toList(), applied, order.getAddress(), order.getPhone1(), order.getPhone2(),
                order.getTotalAmount(), order.getCurrency(), order.getDiscountAmount(), order.getOrderStatus(), order.getTrackingNumber());
    }
}
