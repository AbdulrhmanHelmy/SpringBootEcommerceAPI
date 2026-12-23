package com.helmy.ecommerce.notification;

import com.helmy.ecommerce.audit.AuditService;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Service
public class NotificationOutboxService {
    private static final int MAX_ATTEMPTS = 5;
    private final NotificationOutboxRepository outbox;
    private final NotificationDelivery delivery;
    private final AuditService audit;

    public NotificationOutboxService(NotificationOutboxRepository outbox, NotificationDelivery delivery, AuditService audit) {
        this.outbox = outbox;
        this.delivery = delivery;
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(Long userId, Long orderId, NotificationType type) {
        NotificationOutbox event = new NotificationOutbox();
        event.setUserId(userId);
        event.setOrderId(orderId);
        event.setEventType(type);
        event.setEventKey(orderId + ":" + type.name());
        event.setNextAttemptAt(now());
        outbox.save(event);
        audit.record(type.name(), "ORDER", orderId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Optional<Claim> claim() {
        return outbox.nextDue(now()).flatMap(event -> {
            if (event.getAttempts() >= MAX_ATTEMPTS) {
                finishFailure(event, "LEASE_EXPIRED");
                return Optional.empty();
            }
            String token = UUID.randomUUID().toString();
            event.setAttempts(event.getAttempts() + 1);
            event.setStatus(OutboxStatus.PROCESSING);
            event.setClaimToken(token);
            event.setLeaseUntil(now().plusMinutes(2));
            return Optional.of(new Claim(event.getId(), token));
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean deliver(Claim claim) {
        NotificationOutbox event = locked(claim.id());
        if (!ownsClaim(event, claim)) {
            return false;
        }
        delivery.deliver(event);
        event.setStatus(OutboxStatus.DELIVERED);
        clearLease(event);
        event.setFailureCode(null);
        return true;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void failed(Claim claim) {
        NotificationOutbox event = locked(claim.id());
        if (ownsClaim(event, claim)) {
            finishFailure(event, "DELIVERY_FAILED");
        }
    }

    private void finishFailure(NotificationOutbox event, String code) {
        clearLease(event);
        event.setFailureCode(code);
        if (event.getAttempts() >= MAX_ATTEMPTS) {
            event.setStatus(OutboxStatus.DEAD);
        } else {
            event.setStatus(OutboxStatus.PENDING);
            event.setNextAttemptAt(now().plusSeconds(5L * (1L << (event.getAttempts() - 1))));
        }
    }

    private void clearLease(NotificationOutbox event) {
        event.setLeaseUntil(null);
        event.setClaimToken(null);
    }

    private boolean ownsClaim(NotificationOutbox event, Claim claim) {
        return event.getStatus() == OutboxStatus.PROCESSING && claim.token().equals(event.getClaimToken());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PageResponse<OutboxResponse> list(OutboxStatus status, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = status == null ? outbox.findAll(pageable) : outbox.findByStatus(status, pageable);
        return PageResponse.from(result.map(OutboxResponse::from));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OutboxResponse retry(Long id) {
        NotificationOutbox event = locked(id);
        if (event.getStatus() != OutboxStatus.DEAD) {
            throw new ConflictException("Only dead-letter events can be retried");
        }
        event.setStatus(OutboxStatus.PENDING);
        event.setAttempts(0);
        event.setFailureCode(null);
        event.setNextAttemptAt(now());
        audit.record("NOTIFICATION_RETRY", "OUTBOX", id);
        return OutboxResponse.from(event);
    }

    private NotificationOutbox locked(Long id) {
        return outbox.lock(id).orElseThrow(() -> new ResourceNotFoundException("Notification event not found"));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    public record Claim(Long id, String token) {}
}
