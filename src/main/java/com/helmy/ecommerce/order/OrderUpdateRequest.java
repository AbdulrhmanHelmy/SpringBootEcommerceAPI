package com.helmy.ecommerce.order;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderUpdateRequest(@Size(max = 255) String address,
                                 @Pattern(regexp = "[+0-9][0-9 ()-]{4,29}|") String phone1,
                                 @Pattern(regexp = "[+0-9][0-9 ()-]{4,29}|") String phone2,
                                 @Size(max = 64) String couponCode) {
}
