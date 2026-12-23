package com.helmy.ecommerce.promotion;

import com.helmy.ecommerce.common.ApiResponse;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

@RestController
@RequestMapping({"/v1/coupon", "/coupon"})
public class CouponQuoteController {
    private final CouponService coupons;

    public CouponQuoteController(CouponService coupons) {
        this.coupons = coupons;
    }

    @GetMapping("/validate")
    public ApiResponse<CouponService.CouponQuote> validate(@RequestParam @NotBlank @Size(max = 64) String code,
            @RequestParam @DecimalMin("0") @Digits(integer = 17, fraction = 2) BigDecimal subtotal) {
        return new ApiResponse<>("Coupon eligible", coupons.quote(code, subtotal));
    }
}
