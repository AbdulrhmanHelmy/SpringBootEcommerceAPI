package com.helmy.ecommerce.audit;

import com.helmy.ecommerce.common.PageResponse;
import com.helmy.ecommerce.user.User;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class AuditService {
    private final AuditRepository entries;

    public AuditService(AuditRepository entries) {
        this.entries = entries;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String action, String resourceType, Long resourceId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        AuditEntry entry = new AuditEntry();
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            entry.setActorId(user.getId());
        }
        entry.setAction(action);
        entry.setResourceType(resourceType);
        entry.setResourceId(resourceId);
        entry.setOccurredAt(LocalDateTime.now(ZoneOffset.UTC));
        entries.save(entry);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PageResponse<AuditResponse> list(String resourceType, Long resourceId, int page, int size) {
        if ((resourceType == null) != (resourceId == null)) {
            throw new IllegalArgumentException("Resource type and ID must be supplied together");
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = resourceType == null ? entries.findAll(pageable)
                : entries.findByResourceTypeAndResourceId(resourceType, resourceId, pageable);
        return PageResponse.from(result.map(AuditResponse::from));
    }
}
