package com.helmy.ecommerce.promotion;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping({"/v1/admin/coupon", "/admin/coupon"})
public class CouponController {
    private final CouponService coupons;

    public CouponController(CouponService coupons) {
        this.coupons = coupons;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ApiResponse<CouponResponse>> create(@Valid @RequestBody CouponRequest request) {
        CouponResponse coupon = coupons.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/v1/admin/coupon/{id}").buildAndExpand(coupon.id()).toUri())
                .body(new ApiResponse<>("Coupon created", coupon));
    }

    @GetMapping
    public ApiResponse<PageResponse<CouponResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Coupons retrieved", coupons.list(page, size));
    }

    @PutMapping("/{id}")
    public ApiResponse<CouponResponse> update(@PathVariable @Positive Long id,
                                              @Valid @RequestBody CouponUpdateRequest request) {
        return new ApiResponse<>("Coupon updated", coupons.update(id, request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CouponResponse> get(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Coupon retrieved", coupons.findById(id));
    }

    @GetMapping("/code")
    public ApiResponse<CouponResponse> code(@RequestParam @NotBlank @Size(max = 64) String code) {
        return new ApiResponse<>("Coupon retrieved", coupons.findByCode(code));
    }
}
