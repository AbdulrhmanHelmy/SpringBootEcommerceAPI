package com.helmy.ecommerce.promotion;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CouponServiceTest {
    private final CouponRepository repository = mock(CouponRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final AuditService audit = mock(AuditService.class);
    private final CouponService service = new CouponService(repository, entityManager, audit);

    @Test
    void createsNormalizedDiscountAndRejectsDuplicateOrInvalidTerms() {
        LocalDate expiry = LocalDate.now().plusDays(1);
        CouponRequest request = new CouponRequest("summer", DiscountType.PERCENTAGE, new BigDecimal("12.50"), expiry, BigDecimal.ZERO, 2);
        when(repository.save(any(Coupon.class))).thenAnswer(call -> {
            Coupon coupon = call.getArgument(0);
            coupon.setId(1L);
            return coupon;
        });
        assertThat(service.create(request).code()).isEqualTo("SUMMER");
        verify(audit).record("COUPON_CREATED", "COUPON", 1L);
        Coupon existing = coupon(1, "SUMMER", DiscountType.PERCENTAGE, "12.50", 0);
        when(repository.findByCode("SUMMER")).thenReturn(Optional.of(existing));
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(ConflictException.class);
        for (BigDecimal value : new BigDecimal[]{null, BigDecimal.ZERO, new BigDecimal("-1"), new BigDecimal("100.01")}) {
            assertThatThrownBy(() -> service.create(new CouponRequest("NEW", DiscountType.PERCENTAGE, value, expiry, BigDecimal.ZERO, 2)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> service.create(new CouponRequest("NEW", null, BigDecimal.ONE, expiry, BigDecimal.ZERO, 2)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void replacementLocksInIdentifierOrderAndDoesNotRedeemSameCodeTwice() {
        Coupon first = coupon(1, "FIRST", DiscountType.FIXED, "25.00", 1);
        Coupon second = coupon(2, "SECOND", DiscountType.PERCENTAGE, "10.00", 0);
        when(repository.findIdByCode("SECOND")).thenReturn(Optional.of(2L));
        when(repository.findIdByCode("FIRST")).thenReturn(Optional.of(1L));
        assertThat(service.replace(1L, "second", new BigDecimal("3.50")).orElseThrow().discount()).isEqualByComparingTo("0.35");
        var ordered = inOrder(repository, entityManager);
        ordered.verify(repository).findIdByCode("SECOND");
        ordered.verify(repository).findByIdForUpdate(1L);
        ordered.verify(entityManager).refresh(first, LockModeType.PESSIMISTIC_WRITE);
        ordered.verify(repository).findByIdForUpdate(2L);
        assertThat(first.getUsedCount()).isZero();
        assertThat(second.getUsedCount()).isEqualTo(1);
        assertThat(service.replace(2L, "SECOND", new BigDecimal("3.50"))).isEmpty();
        assertThat(second.getUsedCount()).isEqualTo(1);
        assertThat(service.replace(2L, "FIRST", new BigDecimal("3.50")).orElseThrow().discount()).isEqualByComparingTo("3.50");
        assertThat(first.getUsedCount()).isEqualTo(1);
        assertThat(second.getUsedCount()).isZero();
        service.release(1L);
        assertThatThrownBy(() -> service.release(1L)).isInstanceOf(ConflictException.class);
        assertThat(first.getUsedCount()).isZero();
    }

    @Test
    void invalidReplacementLeavesPreviousRedemptionAndQuoteNeverConsumesUsage() {
        Coupon current = coupon(1, "FIRST", DiscountType.FIXED, "2.00", 1);
        Coupon target = coupon(2, "TARGET", DiscountType.PERCENTAGE, "20.00", 0);
        when(repository.findIdByCode("TARGET")).thenReturn(Optional.of(2L));
        when(repository.findByCode("TARGET")).thenReturn(Optional.of(target));
        target.setMinOrderValue(new BigDecimal("10.00"));
        rejectedReplacement();
        target.setMinOrderValue(BigDecimal.ZERO);
        target.setExpiryDate(LocalDate.now().minusDays(1));
        rejectedReplacement();
        target.setExpiryDate(LocalDate.now());
        target.setUsedCount(target.getMaxUsage());
        rejectedReplacement();
        target.setUsedCount(0);
        target.setCode("RENAMED");
        assertThatThrownBy(() -> service.replace(1L, "TARGET", BigDecimal.ONE)).isInstanceOf(ConflictException.class);
        target.setCode("TARGET");
        assertThat(current.getUsedCount()).isEqualTo(1);
        assertThat(target.getUsedCount()).isZero();
        assertThat(service.quote("target", new BigDecimal("1.25")).total()).isEqualByComparingTo("1.00");
        assertThat(target.getUsedCount()).isZero();
        assertThatThrownBy(() -> service.quote("missing", BigDecimal.ONE)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.replace(null, "missing", BigDecimal.ONE)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void administratorCanChangeTermsButCannotExceedExistingRedemptions() {
        Coupon first = coupon(1, "FIRST", DiscountType.FIXED, "2.00", 2);
        Coupon duplicate = coupon(2, "OTHER", DiscountType.FIXED, "2.00", 0);
        when(repository.findByCode("OTHER")).thenReturn(Optional.of(duplicate));
        assertThatThrownBy(() -> service.update(1L, new CouponUpdateRequest("other", null, null, null, null, null)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.update(1L, new CouponUpdateRequest(null, null, null, null, null, 1)))
                .isInstanceOf(ConflictException.class);
        LocalDate expiry = LocalDate.now().plusDays(5);
        when(repository.findByCode("FIRST")).thenReturn(Optional.of(first));
        var updated = service.update(1L, new CouponUpdateRequest("first", DiscountType.PERCENTAGE, new BigDecimal("15"), expiry, new BigDecimal("5"), 3));
        assertThat(updated.discountType()).isEqualTo(DiscountType.PERCENTAGE);
        assertThat(updated.discountValue()).isEqualByComparingTo("15.00");
        assertThat(updated.minOrderValue()).isEqualByComparingTo("5.00");
        assertThat(updated.expiryDate()).isEqualTo(expiry);
        assertThat(updated.usedCount()).isEqualTo(2);
        assertThat(updated.maxUsage()).isEqualTo(3);
        when(repository.findById(1L)).thenReturn(Optional.of(first));
        assertThat(service.findById(1L)).isEqualTo(service.findByCode("first"));
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.findByCode("missing")).isInstanceOf(ResourceNotFoundException.class);
    }

    private void rejectedReplacement() {
        assertThatThrownBy(() -> service.replace(1L, "TARGET", BigDecimal.ONE)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.quote("TARGET", BigDecimal.ONE)).isInstanceOf(ConflictException.class);
    }

    private Coupon coupon(long id, String code, DiscountType type, String discount, int used) {
        Coupon coupon = new Coupon();
        coupon.setId(id);
        coupon.setCode(code);
        coupon.setDiscountType(type);
        coupon.setDiscountValue(new BigDecimal(discount));
        coupon.setExpiryDate(LocalDate.now().plusDays(1));
        coupon.setMinOrderValue(BigDecimal.ZERO);
        coupon.setMaxUsage(5);
        coupon.setUsedCount(used);
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(coupon));
        return coupon;
    }
}
