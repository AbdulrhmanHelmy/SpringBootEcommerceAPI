package com.helmy.ecommerce.notification;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/admin/notifications", "/admin/notifications"})
public class NotificationAdminController {
    private final NotificationOutboxService outbox;

    public NotificationAdminController(NotificationOutboxService outbox) {
        this.outbox = outbox;
    }

    @GetMapping
    public ApiResponse<PageResponse<OutboxResponse>> list(@RequestParam(required = false) OutboxStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Notification events retrieved", outbox.list(status, page, size));
    }

    @PostMapping("/{id}/retry")
    public ApiResponse<OutboxResponse> retry(@PathVariable @Positive Long id) {
        return new ApiResponse<>("Notification event queued", outbox.retry(id));
    }
}
