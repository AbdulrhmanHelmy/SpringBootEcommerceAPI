package com.helmy.ecommerce.user;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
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

    public Double addBalance(User user, Double amount) {
        user.setBalance(user.getBalance() + amount);
        users.save(user);
        return user.getBalance();
    }
}
