package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserRepository;

import com.helmy.ecommerce.auth.EmailVerificationToken.Purpose;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Locale;

@Service
public class AccountService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final SessionService sessions;
    private final EmailVerificationService verification;
    private final AccountRateLimiter limiter;
    private final TransactionTemplate registrationTransaction;

    public AccountService(UserRepository users, PasswordEncoder encoder, AuthenticationManager authenticationManager,
                       SessionService sessions, EmailVerificationService verification, AccountRateLimiter limiter,
                       PlatformTransactionManager transactionManager) {
        this.users = users;
        this.encoder = encoder;
        this.authenticationManager = authenticationManager;
        this.sessions = sessions;
        this.verification = verification;
        this.limiter = limiter;
        this.registrationTransaction = new TransactionTemplate(transactionManager);
    }
    public void register(AuthRequests.Registration request) {
        String email = normalizeEmail(request.email());
        limiter.checkAccount("register", email, 3);
        PasswordPolicy.validate(request.password());
        String passwordHash = encoder.encode(request.password());
        try {
            registrationTransaction.executeWithoutResult(status -> {
                if (users.findByEmailIgnoreCase(email).isPresent()) {
                    return;
                }
                User user = new User();
                user.setEmail(email);
                user.setPassword(passwordHash);
                user.setUsername(request.username().trim());
                users.saveAndFlush(user);
                verification.issue(user, Purpose.VERIFY_EMAIL);
            });
        } catch (DataIntegrityViolationException exception) {
            if (users.findByEmailIgnoreCase(email).isEmpty()) {
                throw exception;
            }
        }
    }
    public TokenPair login(AuthRequests.Login request) {
        String email = normalizeEmail(request.email());
        limiter.checkAccount("login", email, 8);
        if (!PasswordPolicy.isSupportedForLogin(request.password())) {
            throw new BadCredentialsException("Invalid authentication credentials");
        }
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = (User) authentication.getPrincipal();
        if (!Boolean.TRUE.equals(user.getIsVerified())) {
            throw new BadCredentialsException("Invalid authentication credentials");
        }
        return sessions.create(user.getId(), user.getPassword());
    }

    public void resendVerification(String email) {
        requestAccountToken(email, Purpose.VERIFY_EMAIL);
    }

    public void requestPasswordReset(String email) {
        requestAccountToken(email, Purpose.RESET_PASSWORD);
    }

    private void requestAccountToken(String suppliedEmail, Purpose purpose) {
        String email = normalizeEmail(suppliedEmail);
        limiter.checkAccount(purpose.name(), email, 3);
        users.findByEmailIgnoreCase(email).ifPresent(user -> verification.issue(user, purpose));
    }
    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
