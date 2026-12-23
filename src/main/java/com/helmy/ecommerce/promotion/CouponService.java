package com.helmy.ecommerce.promotion;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

@Service
public class CouponService {
    private final CouponRepository coupons;
    private final EntityManager entityManager;
    private final AuditService audit;

    public CouponService(CouponRepository coupons, EntityManager entityManager, AuditService audit) {
        this.coupons = coupons;
        this.entityManager = entityManager;
        this.audit = audit;
    }

    @Transactional
    public CouponResponse create(CouponRequest request) {
        validateDiscount(request.discountType(), request.discountValue());
        String code = normalize(request.code());
        if (coupons.findByCode(code).isPresent()) {
            throw new ConflictException("Coupon code already exists");
        }
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setDiscountType(request.discountType());
        coupon.setDiscountValue(Money.amount(request.discountValue()));
        coupon.setMaxUsage(request.maxUsage());
        coupon.setMinOrderValue(Money.amount(request.minOrderValue()));
        coupon.setExpiryDate(request.expiryDate());
        coupons.save(coupon);
        audit.record("COUPON_CREATED", "COUPON", coupon.getId());
        return CouponResponse.from(coupon);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<AppliedDiscount> replace(Long previousId, String code, BigDecimal subtotal) {
        String normalized = normalize(code);
        Long targetId = coupons.findIdByCode(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        if (targetId.equals(previousId)) {
            return Optional.empty();
        }
        Coupon previous = null;
        Coupon target;
        if (previousId != null && previousId < targetId) {
            previous = lock(previousId);
            target = lock(targetId);
        } else {
            target = lock(targetId);
            if (previousId != null) {
                previous = lock(previousId);
            }
        }
        if (!normalized.equalsIgnoreCase(target.getCode()) || subtotal.compareTo(target.getMinOrderValue()) < 0
                || target.getExpiryDate().isBefore(LocalDate.now()) || target.getUsedCount() >= target.getMaxUsage()) {
            throw new ConflictException("Coupon is not eligible");
        }
        if (previous != null) {
            decrement(previous);
        }
        target.setUsedCount(target.getUsedCount() + 1);
        BigDecimal discount = target.getDiscountType() == DiscountType.PERCENTAGE
                ? Money.percentage(subtotal, target.getDiscountValue()) : target.getDiscountValue();
        return Optional.of(new AppliedDiscount(target, discount.min(subtotal)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void release(Long id) {
        decrement(lock(id));
    }

    @Transactional(readOnly = true)
    public CouponQuote quote(String code, BigDecimal subtotal) {
        Coupon coupon = coupons.findByCode(normalize(code)).orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        BigDecimal amount = Money.amount(subtotal);
        if (amount.compareTo(coupon.getMinOrderValue()) < 0 || coupon.getExpiryDate().isBefore(LocalDate.now())
                || coupon.getUsedCount() >= coupon.getMaxUsage()) {
            throw new ConflictException("Coupon is not eligible");
        }
        BigDecimal discount = coupon.getDiscountType() == DiscountType.PERCENTAGE
                ? Money.percentage(amount, coupon.getDiscountValue()) : coupon.getDiscountValue();
        return new CouponQuote(coupon.getCode(), discount.min(amount), amount.subtract(discount.min(amount)));
    }

    public record CouponQuote(String code, BigDecimal discount, BigDecimal total) {}

    @Transactional(readOnly = true)
    public PageResponse<CouponResponse> list(int page, int size) {
        return PageResponse.from(coupons.findAll(PageRequest.of(page, size, Sort.by("id"))).map(CouponResponse::from));
    }

    @Transactional(readOnly = true)
    public CouponResponse findById(Long id) {
        return CouponResponse.from(coupons.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon not found")));
    }

    @Transactional(readOnly = true)
    public CouponResponse findByCode(String code) {
        return CouponResponse.from(coupons.findByCode(normalize(code))
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found")));
    }

    @Transactional
    public CouponResponse update(Long id, CouponUpdateRequest request) {
        Coupon coupon = lock(id);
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
            coupon.setDiscountValue(Money.amount(request.discountValue()));
        }
        validateDiscount(coupon.getDiscountType(), coupon.getDiscountValue());
        if (request.minOrderValue() != null) {
            coupon.setMinOrderValue(Money.amount(request.minOrderValue()));
        }
        if (request.expiryDate() != null) {
            coupon.setExpiryDate(request.expiryDate());
        }
        audit.record("COUPON_UPDATED", "COUPON", id);
        return CouponResponse.from(coupon);
    }

    private Coupon lock(Long id) {
        Coupon coupon = coupons.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        entityManager.refresh(coupon, LockModeType.PESSIMISTIC_WRITE);
        return coupon;
    }

    private void decrement(Coupon coupon) {
        if (coupon.getUsedCount() <= 0) {
            throw new ConflictException("Coupon redemption count is inconsistent");
        }
        coupon.setUsedCount(coupon.getUsedCount() - 1);
    }

    private void validateDiscount(DiscountType type, BigDecimal value) {
        if (type == null || value == null || value.signum() <= 0
                || (type == DiscountType.PERCENTAGE && value.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new IllegalArgumentException("Invalid discount");
        }
    }

    private String normalize(String code) {
        return code.toUpperCase(Locale.ROOT);
    }

    public record AppliedDiscount(Coupon coupon, BigDecimal discount) {
    }
}
