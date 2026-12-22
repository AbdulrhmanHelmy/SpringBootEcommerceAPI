package com.helmy.ecommerce.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping({"/v1/admin", "/admin"})
public class AdminController {
    private final EmailVerificationService verification;
    private final SessionService sessions;

    public AdminController(EmailVerificationService verification, SessionService sessions) {
        this.verification = verification;
        this.sessions = sessions;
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
