package com.helmy.ecommerce.order;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping({"/v1/orders", "/orders"})
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ApiResponse<OrderResponse>> checkout(@Valid @RequestBody OrderRequest request, @RequestHeader(value = "Idempotency-Key", required = false) @Size(max = 128) @Pattern(regexp = "[A-Za-z0-9._-]+") String key) {
        OrderResponse order = orders.checkout(request, key);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/v1/orders/{id}").buildAndExpand(order.id()).toUri())
                .body(new ApiResponse<>("Order created", order));
    }

    @GetMapping("/all")
    public ApiResponse<PageResponse<OrderResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Orders retrieved", orders.getAllOrders(page, size));
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderResponse>> history(@RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Orders retrieved", orders.history(page, size));
    }

    @PutMapping("/admin/{id}/status")
    public ApiResponse<OrderResponse> transition(@PathVariable @Positive Long id, @Valid @RequestBody OrderTransitionRequest request) {
        return new ApiResponse<>("Order status updated", orders.transition(id, request));
    }

    @PutMapping("/admin/{id}/return")
    public ApiResponse<OrderResponse> returnOrder(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "false") boolean cashRefundConfirmed) {
        return new ApiResponse<>("Order returned", orders.returnOrder(id, cashRefundConfirmed));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> get(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Order retrieved", orders.get(id));
    }

    @PutMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> cancel(@PathVariable @Positive Long id) {
        orders.cancelOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/update")
    public ApiResponse<OrderResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody OrderUpdateRequest request) {
        return new ApiResponse<>("Order updated", orders.updateOrder(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        orders.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }
}
