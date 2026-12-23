package com.helmy.ecommerce.user;

import jakarta.validation.constraints.*;

public record AddressRequest(@NotBlank @Size(max = 80) String label,
                             @NotBlank @Size(max = 255) String address,
                             @NotBlank @Pattern(regexp = "[+0-9][0-9 ()-]{4,29}") String phone) {}
