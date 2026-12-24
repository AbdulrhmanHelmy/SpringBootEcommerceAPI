package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserProfile;
import com.helmy.ecommerce.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class SessionService {
    private final SessionRepository sessions;
    private final UserRepository users;
    private final JwtService jwt;
    private final EntityManager entityManager;
    private final long refreshDays;
    private final AuditService audit;

    public SessionService(SessionRepository sessions, UserRepository users, JwtService jwt, EntityManager entityManager, AuditService audit,
                          @Value("${ecommerce.security.refresh-days:7}") long refreshDays) {
        if (refreshDays < 1 || refreshDays > 30) {
            throw new IllegalArgumentException("Invalid refresh lifetime");
        }
        this.sessions = sessions;
        this.users = users;
        this.jwt = jwt;
        this.entityManager = entityManager;
        this.refreshDays = refreshDays;
        this.audit = audit;
    }

    @Transactional
    public TokenPair create(Long userId, String authenticatedPasswordHash) {
        User lockedUser = lockUser(userId);
        if (!lockedUser.isEnabled() || !Boolean.TRUE.equals(lockedUser.getIsVerified())
                || !lockedUser.getPassword().equals(authenticatedPasswordHash)) {
            throw invalidSession();
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        audit.record("SESSION_CREATED", "USER", userId);
        return issue(lockedUser, UUID.randomUUID().toString(), now, now.plusDays(refreshDays));
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public TokenPair refresh(String refreshToken) {
        String digest = TokenGenerator.digest(refreshToken);
        Long userId = sessions.findUserIdByToken(digest).orElseThrow(SessionService::invalidSession);
        User user = lockUser(userId);
        Session previous = sessions.findByRefreshTokenHashAndFamilyIdIsNotNull(digest)
                .orElseThrow(SessionService::invalidSession);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (previous.getRevokedAt() != null) {
            sessions.revokeFamily(previous.getFamilyId(), now);
            audit.record("SESSION_REPLAY_REVOKED", "USER", userId);
            throw invalidSession();
        }
        if (!previous.getEndTime().isAfter(now) || !user.isEnabled()
                || !Boolean.TRUE.equals(user.getIsVerified())) {
            throw invalidSession();
        }
        previous.setRevokedAt(now);
        sessions.save(previous);
        return issue(user, previous.getFamilyId(), now, previous.getEndTime());
    }

    @Transactional
    public void logout(Long userId, Long sessionId) {
        lockUser(userId);
        sessions.findByIdAndUserIdAndFamilyIdIsNotNull(sessionId, userId)
                .ifPresent(session -> sessions.revokeFamily(session.getFamilyId(), LocalDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional(readOnly = true)
    public User authenticate(Long userId, Long sessionId) {
        User user = sessions.findActiveSession(sessionId, userId, LocalDateTime.now(ZoneOffset.UTC))
                .orElseThrow(SessionService::invalidSession).getUser();
        if (!user.isEnabled() || !Boolean.TRUE.equals(user.getIsVerified())) {
            throw invalidSession();
        }
        return user;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserProfile setCustomerActive(Long id, boolean active) {
        User user = lockUser(id);
        if (user.getRole() != Role.USER) {
            throw new AccessDeniedException("Only customers may be managed");
        }
        user.setIsActive(active);
        sessions.revokeAll(id, LocalDateTime.now(ZoneOffset.UTC));
        audit.record(active ? "CUSTOMER_ENABLED" : "CUSTOMER_DISABLED", "USER", id);
        return UserProfile.from(user);
    }

    @Transactional
    public void deleteExpiredSessions() {
        sessions.deleteExpired(LocalDateTime.now(ZoneOffset.UTC));
    }

    private User lockUser(Long id) {
        User user = users.findByIdForUpdate(id).orElseThrow(SessionService::invalidSession);
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    private TokenPair issue(User user, String familyId, LocalDateTime now, LocalDateTime expiry) {
        String refreshToken = TokenGenerator.generate();
        Session session = new Session();
        session.setUser(user);
        session.setRefreshTokenHash(TokenGenerator.digest(refreshToken));
        session.setFamilyId(familyId);
        session.setStartTime(now);
        session.setEndTime(expiry);
        Session saved = sessions.saveAndFlush(session);
        return new TokenPair(jwt.generateToken(user.getId(), saved.getId()), refreshToken,
                jwt.accessSeconds(), "Bearer");
    }

    private static BadCredentialsException invalidSession() {
        return new BadCredentialsException("Invalid authentication credentials");
    }
}
