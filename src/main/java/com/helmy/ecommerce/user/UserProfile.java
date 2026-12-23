package com.helmy.ecommerce.user;
import java.math.BigDecimal;

public record UserProfile(Long id, String email, String username, Role role, BigDecimal balance, boolean verified) {
    public static UserProfile from(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(),
                user.getBalance(), Boolean.TRUE.equals(user.getIsVerified()));
    }
}
