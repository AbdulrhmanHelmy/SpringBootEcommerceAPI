package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.common.ApiResponse;
import com.helmy.ecommerce.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/v1/auth", "/auth"})
public class AuthController {
    private final AccountService accounts;
    private final UserService users;
    private final EmailVerificationService verification;
    private final SessionService sessions;

    public AuthController(AccountService accounts, UserService users, EmailVerificationService verification, SessionService sessions) {
        this.accounts = accounts;
        this.users = users;
        this.verification = verification;
        this.sessions = sessions;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenPair>> login(@Valid @RequestBody AuthRequests.Login request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ApiResponse<>("Authenticated", accounts.login(request)));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody AuthRequests.Registration request) {
        accounts.register(request);
        return accepted();
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Void>> verify(@Valid @RequestBody AuthRequests.Token request) {
        verification.verifyToken(request.token());
        return ResponseEntity.ok(new ApiResponse<>("Account verified", null));
    }

    @PostMapping("/verification/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<ApiResponse<Void>> resend(@Valid @RequestBody AuthRequests.EmailAddress request) {
        accounts.resendVerification(request.email());
        return accepted();
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody AuthRequests.EmailAddress request) {
        accounts.requestPasswordReset(request.email());
        return accepted();
    }

    @PostMapping("/password/reset")
    public ResponseEntity<ApiResponse<Void>> reset(@Valid @RequestBody AuthRequests.PasswordReset request) {
        verification.resetPassword(request.token(), request.password());
        return ResponseEntity.ok(new ApiResponse<>("Password reset", null));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenPair>> refresh(@Valid @RequestBody AuthRequests.Token request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ApiResponse<>("Authenticated", sessions.refresh(request.token())));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> logout(Authentication authentication) {
        sessions.logout(users.currentUserId(), (Long) authentication.getDetails());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<ApiResponse<Void>> accepted() {
        return ResponseEntity.accepted().body(new ApiResponse<>("If eligible, account instructions will be sent", null));
    }
}
