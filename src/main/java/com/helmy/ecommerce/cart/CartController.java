package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.common.ApiResponse;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/cart", "/cart"})
public class CartController {
    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @GetMapping
    public ApiResponse<CartResponse> get() {
        return new ApiResponse<>("Cart retrieved", carts.get());
    }

    @PostMapping
    public ApiResponse<CartResponse> add(@RequestParam @Positive Long productId, @RequestParam @Positive int quantity) {
        return new ApiResponse<>("Cart updated", carts.add(productId, quantity));
    }

    @PostMapping("/remove")
    public ApiResponse<CartResponse> remove(@RequestParam @Positive Long productId) {
        return new ApiResponse<>("Cart updated", carts.remove(productId));
    }

    @PostMapping("/update")
    public ApiResponse<CartResponse> update(@RequestParam @Positive Long productId,
                                           @RequestParam @PositiveOrZero int quantity) {
        return new ApiResponse<>("Cart updated", carts.update(productId, quantity));
    }

    @PostMapping("/clear")
    public ApiResponse<CartResponse> clear() {
        return new ApiResponse<>("Cart cleared", carts.clear());
    }
}
