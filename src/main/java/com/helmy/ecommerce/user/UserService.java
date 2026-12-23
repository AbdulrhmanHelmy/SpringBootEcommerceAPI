package com.helmy.ecommerce.user;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import com.helmy.ecommerce.common.Money;
import com.helmy.ecommerce.common.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.math.BigDecimal;

@Service
public class UserService {
    private final UserRepository users;
    private final EntityManager entityManager;

    public UserService(UserRepository users, EntityManager entityManager) {
        this.users = users;
        this.entityManager = entityManager;
    }

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof User user)) {
            throw new BadCredentialsException("Authentication required");
        }
        return user;
    }

    public Long currentUserId() {
        return getCurrentUser().getId();
    }

    public UserProfile profile() {
        return UserProfile.from(getCurrentUser());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public User lockUser(Long id) {
        User user = users.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    public BigDecimal addBalance(User user, BigDecimal amount) {
        user.setBalance(Money.amount(user.getBalance().add(amount)));
        users.save(user);
        return user.getBalance();
    }
}
