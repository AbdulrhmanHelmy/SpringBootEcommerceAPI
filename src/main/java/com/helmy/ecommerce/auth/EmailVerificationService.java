package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.auth.EmailVerificationToken.Purpose;
import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class EmailVerificationService {
    private final EmailVerificationTokenRepository tokens;
    private final UserRepository users;
    private final SessionRepository sessions;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher events;
    private final EntityManager entityManager;
    private final AuditService audit;

    public EmailVerificationService(EmailVerificationTokenRepository tokens, UserRepository users,
                                    SessionRepository sessions, PasswordEncoder encoder,
                                    ApplicationEventPublisher events, EntityManager entityManager, AuditService audit) {
        this.tokens = tokens;
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.events = events;
        this.entityManager = entityManager;
        this.audit = audit;
    }

    @Transactional
    public void issue(User user, Purpose purpose) {
        User lockedUser = users.findByIdForUpdate(user.getId()).orElseThrow();
        entityManager.refresh(lockedUser, LockModeType.PESSIMISTIC_WRITE);
        if (!lockedUser.isEnabled() || (purpose == Purpose.VERIFY_EMAIL && Boolean.TRUE.equals(lockedUser.getIsVerified()))
                || (purpose == Purpose.RESET_PASSWORD && !Boolean.TRUE.equals(lockedUser.getIsVerified()))) {
            return;
        }
        String rawToken = TokenGenerator.generate();
        EmailVerificationToken token = tokens.findByUserId(lockedUser.getId())
                .orElseGet(EmailVerificationToken::new);
        token.setTokenHash(TokenGenerator.digest(rawToken));
        token.setUser(lockedUser);
        token.setPurpose(purpose);
        token.setExpiryDate(now().plusMinutes(15));
        tokens.save(token);
        events.publishEvent(new AccountMail(lockedUser.getEmail(), rawToken, purpose));
    }

    @Transactional
    public void verifyToken(String token) {
        EmailVerificationToken challenge = consume(token, Purpose.VERIFY_EMAIL);
        challenge.getUser().setIsVerified(true);
        audit.record("EMAIL_VERIFIED", "USER", challenge.getUser().getId());
        tokens.delete(challenge);
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordPolicy.validate(newPassword);
        EmailVerificationToken challenge = consume(token, Purpose.RESET_PASSWORD);
        User user = challenge.getUser();
        user.setPassword(encoder.encode(newPassword));
        sessions.revokeAll(user.getId(), now());
        audit.record("PASSWORD_RESET", "USER", user.getId());
        tokens.delete(challenge);
    }

    @Transactional
    public void deleteExpiredTokens() {
        tokens.deleteByExpiryDateBefore(now());
    }

    private EmailVerificationToken consume(String rawToken, Purpose purpose) {
        String digest = TokenGenerator.digest(rawToken);
        Long userId = tokens.findUserIdByTokenAndPurpose(digest, purpose).orElseThrow(this::invalidToken);
        User user = users.findByIdForUpdate(userId).orElseThrow(this::invalidToken);
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        EmailVerificationToken token = tokens.findByUserId(userId).orElseThrow(this::invalidToken);
        if (!user.isEnabled() || !digest.equals(token.getTokenHash()) || token.getPurpose() != purpose
                || !token.getExpiryDate().isAfter(now())) {
            throw invalidToken();
        }
        return token;
    }

    private IllegalArgumentException invalidToken() {
        return new IllegalArgumentException("Invalid or expired account token");
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    public record AccountMail(String email, String token, Purpose purpose) {
        @Override
        public String toString() {
            return "AccountMail[purpose=" + purpose + "]";
        }
    }
}
