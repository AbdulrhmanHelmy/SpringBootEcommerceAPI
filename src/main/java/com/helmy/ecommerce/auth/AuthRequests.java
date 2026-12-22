package com.helmy.ecommerce.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {
    }

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {
        @Override
        public String toString() {
            return "Login[redacted]";
        }
    }

    public record Registration(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password,
            @NotBlank @Size(max = 100) String username) {
        @Override
        public String toString() {
            return "Registration[redacted]";
        }
    }

    public record Token(
            @NotBlank @Size(min = 43, max = 43) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String token) {
        @Override
        public String toString() {
            return "Token[redacted]";
        }
    }

    public record EmailAddress(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record PasswordReset(
            @NotBlank @Size(min = 43, max = 43) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String token,
            @NotBlank @Size(min = 12, max = 72) @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {
        @Override
        public String toString() {
            return "PasswordReset[redacted]";
        }
    }
}
