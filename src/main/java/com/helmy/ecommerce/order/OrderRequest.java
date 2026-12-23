package com.helmy.ecommerce.order;

import jakarta.validation.constraints.*;

public record OrderRequest(
        @NotBlank @Size(max = 255) String address,
        @NotBlank @Pattern(regexp = "[+0-9][0-9 ()-]{4,29}") String phone1,
        @Pattern(regexp = "[+0-9][0-9 ()-]{4,29}|") String phone2,
        @Size(max = 64) String couponCode) {
}
