package com.helmy.ecommerce.audit;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/admin/audit", "/admin/audit"})
public class AuditController {
    private final AuditService audit;

    public AuditController(AuditService audit) {
        this.audit = audit;
    }

    @GetMapping
    public ApiResponse<PageResponse<AuditResponse>> list(@RequestParam(required = false) @Size(max = 40) String resourceType,
            @RequestParam(required = false) @Positive Long resourceId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Audit entries retrieved", audit.list(resourceType, resourceId, page, size));
    }
}
