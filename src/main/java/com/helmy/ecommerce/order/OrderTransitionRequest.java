package com.helmy.ecommerce.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrderTransitionRequest(@NotNull OrderStatus status, @Size(max = 100) String trackingNumber) {}
