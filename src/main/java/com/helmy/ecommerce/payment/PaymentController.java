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

    @PostMapping("/test")
    public ApiResponse<PaymentResponse> test(@RequestParam @Positive Long orderId) {
        return new ApiResponse<>("Test payment method recorded", payments.recordTestMethod(orderId));
    }
}
