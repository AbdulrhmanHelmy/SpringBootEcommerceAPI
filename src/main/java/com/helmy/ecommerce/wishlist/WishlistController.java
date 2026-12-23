package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.common.ApiResponse;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/favourite", "/favourite"})
public class WishlistController {
    private final WishlistService wishlists;

    public WishlistController(WishlistService wishlists) {
        this.wishlists = wishlists;
    }

    @GetMapping
    public ApiResponse<WishlistResponse> get() {
        return new ApiResponse<>("Wishlist retrieved", wishlists.get());
    }

    @PostMapping("/add")
    public ApiResponse<WishlistResponse> add(@RequestParam @Positive Long productId) {
        return new ApiResponse<>("Wishlist updated", wishlists.add(productId));
    }

    @PostMapping("/remove")
    public ApiResponse<WishlistResponse> remove(@RequestParam @Positive Long productId) {
        return new ApiResponse<>("Wishlist updated", wishlists.remove(productId));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> clear() {
        wishlists.clear();
        return ResponseEntity.noContent().build();
    }
}
