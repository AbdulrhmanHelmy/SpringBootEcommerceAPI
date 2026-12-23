package com.helmy.ecommerce.auth;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {
    private PasswordPolicy() {
    }

    public static void validate(String password) {
        if (password.length() < 12 || !isSupportedForLogin(password)) {
            throw new IllegalArgumentException("Invalid password length");
        }
    }

    public static boolean isSupportedForLogin(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
