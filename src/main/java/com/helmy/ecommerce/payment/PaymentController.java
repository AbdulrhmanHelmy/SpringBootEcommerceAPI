package com.helmy.ecommerce.payment;

import com.helmy.ecommerce.common.ApiResponse;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/payment", "/payment"})
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @GetMapping("/{orderId}")
    public ApiResponse<PaymentResponse> get(@PathVariable @Positive Long orderId) {
        return new ApiResponse<>("Payment retrieved", payments.get(orderId));
    }

    @PostMapping("/test/confirm")
    public ApiResponse<PaymentResponse> confirm(@RequestParam @Positive Long orderId) {
        return new ApiResponse<>("Demonstration payment confirmed", payments.confirmDemo(orderId));
    }

    @PostMapping("/cod")
    public ApiResponse<PaymentResponse> cod(@RequestParam @Positive Long orderId) {
        return new ApiResponse<>("Cash on delivery selected", payments.selectCod(orderId));
    }

    @PostMapping("/admin/cod/collect")
    public ApiResponse<PaymentResponse> collect(@RequestParam @Positive Long orderId) {
        return new ApiResponse<>("Cash on delivery collected", payments.collectCod(orderId));
    }

    @GetMapping("/admin/{orderId}/reconcile")
    public ApiResponse<PaymentReconciliation> reconcile(@PathVariable @Positive Long orderId) {
        return new ApiResponse<>("Payment reconciled", payments.reconcile(orderId));
    }

    @PostMapping("/test")
    public ApiResponse<PaymentResponse> test(@RequestParam @Positive Long orderId) {
        return new ApiResponse<>("Test payment method recorded", payments.recordTestMethod(orderId));
    }
}
