package com.helmy.ecommerce.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(@NotBlank @Size(max = 255) String name,
                              @Size(max = 255) String description) {
}
