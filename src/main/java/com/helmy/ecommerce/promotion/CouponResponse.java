package com.helmy.ecommerce.promotion;

import java.time.LocalDate;

public record CouponResponse(Long id, String code, DiscountType discountType, Double discountValue,
                             LocalDate expiryDate, Double minOrderValue, Integer maxUsage, Integer usedCount) {
    static CouponResponse from(Coupon coupon) {
        return new CouponResponse(coupon.getId(), coupon.getCode(), coupon.getDiscountType(), coupon.getDiscountValue(),
                coupon.getExpiryDate(), coupon.getMinOrderValue(), coupon.getMaxUsage(), coupon.getUsedCount());
    }
}
