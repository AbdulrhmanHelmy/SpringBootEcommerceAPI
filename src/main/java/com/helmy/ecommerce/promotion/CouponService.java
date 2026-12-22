package com.helmy.ecommerce.promotion;

import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;

@Service
public class CouponService {
    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) {
        this.coupons = coupons;
    }

    @Transactional
    public CouponResponse create(CouponRequest request) {
        validateDiscount(request.discountType(), request.discountValue().doubleValue());
        String code = normalize(request.code());
        if (coupons.findByCode(code).isPresent()) {
            throw new ConflictException("Coupon code already exists");
        }
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDiscountType(request.discountType());
        coupon.setDiscountValue(request.discountValue().doubleValue());
        coupon.setMaxUsage(request.maxUsage());
        coupon.setMinOrderValue(request.minOrderValue().doubleValue());
        coupon.setExpiryDate(request.expiryDate());
        return CouponResponse.from(coupons.save(coupon));
    }

    public Coupon get(String code) {
        return coupons.findByCode(normalize(code))
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
    }

    @Transactional
    public Double use(double orderAmount, String code) {
        Coupon coupon = get(code);
        if (orderAmount < coupon.getMinOrderValue() || coupon.getExpiryDate().isBefore(LocalDate.now())
                || coupon.getUsedCount() >= coupon.getMaxUsage()) {
            throw new ConflictException("Coupon is not eligible");
        }
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        coupons.save(coupon);
        return coupon.getDiscountType() == DiscountType.PERCENTAGE
                ? orderAmount * coupon.getDiscountValue() / 100 : coupon.getDiscountValue();
    }

    @Transactional
    public void cancel(String code) {
        Coupon coupon = get(code);
        coupon.setUsedCount(coupon.getUsedCount() - 1);
        coupons.save(coupon);
    }

    @Transactional(readOnly = true)
    public PageResponse<CouponResponse> list(int page, int size) {
        return PageResponse.from(coupons.findAll(PageRequest.of(page, size, Sort.by("id"))).map(CouponResponse::from));
    }

    @Transactional(readOnly = true)
    public CouponResponse findById(Long id) {
        return CouponResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public CouponResponse findByCode(String code) {
        return CouponResponse.from(get(code));
    }

    @Transactional
    public CouponResponse update(Long id, CouponUpdateRequest request) {
        Coupon coupon = findEntity(id);
        if (request.code() != null) {
            String code = normalize(request.code());
            coupons.findByCode(code).filter(existing -> !existing.getId().equals(id)).ifPresent(existing -> {
                throw new ConflictException("Coupon code already exists");
            });
            coupon.setCode(code);
        }
        if (request.maxUsage() != null) {
            if (request.maxUsage() < coupon.getUsedCount()) {
                throw new ConflictException("Usage limit is below recorded redemptions");
            }
            coupon.setMaxUsage(request.maxUsage());
        }
        if (request.discountType() != null) {
            coupon.setDiscountType(request.discountType());
        }
        if (request.discountValue() != null) {
            coupon.setDiscountValue(request.discountValue().doubleValue());
        }
        validateDiscount(coupon.getDiscountType(), coupon.getDiscountValue());
        if (request.minOrderValue() != null) {
            coupon.setMinOrderValue(request.minOrderValue().doubleValue());
        }
        if (request.expiryDate() != null) {
            coupon.setExpiryDate(request.expiryDate());
        }
        return CouponResponse.from(coupon);
    }

    private Coupon findEntity(Long id) {
        return coupons.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
    }

    private void validateDiscount(DiscountType type, Double value) {
        if (type == null || value == null || !Double.isFinite(value) || value <= 0
                || (type == DiscountType.PERCENTAGE && value > 100)) {
            throw new IllegalArgumentException("Invalid discount");
        }
    }

    private String normalize(String code) {
        return code.toUpperCase(Locale.ROOT);
    }
}
