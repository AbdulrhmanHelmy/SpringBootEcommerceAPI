package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.user.UserProfile;
import com.helmy.ecommerce.user.UserService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/v1/admin", "/admin"})
public class AdminController {
    private final EmailVerificationService verification;
    private final SessionService sessions;
    private final UserService users;

    public AdminController(EmailVerificationService verification, SessionService sessions, UserService users) {
        this.verification = verification;
        this.sessions = sessions;
        this.users = users;
    }

    @GetMapping("/customers")
    public ApiResponse<PageResponse<UserProfile>> customers(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int size) {
        return new ApiResponse<>("Customers retrieved", users.customers(page, size));
    }

    @PutMapping("/customers/{id}/active")
    public ApiResponse<UserProfile> active(
            @PathVariable @Positive Long id,
            @RequestParam boolean active) {
        return new ApiResponse<>("Customer updated", sessions.setCustomerActive(id, active));
    }

    @DeleteMapping("/verification/tokens/expired")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteExpiredTokens() {
        verification.deleteExpiredTokens();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/sessions/expired")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteExpiredSessions() {
        sessions.deleteExpiredSessions();
        return ResponseEntity.noContent().build();
    }
}
