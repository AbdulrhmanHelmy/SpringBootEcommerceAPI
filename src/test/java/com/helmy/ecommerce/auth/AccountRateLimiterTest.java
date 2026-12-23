package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.common.RateLimitExceededException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.*;

class AccountRateLimiterTest {
    @Test
    void limitsEachIdentityWithoutBlockingOtherIdentities() {
        var limiter = new AccountRateLimiter(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        assertThat(limiter.allow("login:first", 2)).isTrue();
        assertThat(limiter.allow("login:first", 2)).isTrue();
        assertThat(limiter.allow("login:first", 2)).isFalse();
        assertThat(limiter.allow("login:second", 2)).isTrue();
    }

    @Test
    void enforcesAccountLimitAndPasswordByteLength() {
        var limiter = new AccountRateLimiter(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        limiter.checkAccount("login", "user@example.test", 1);
        assertThatThrownBy(() -> limiter.checkAccount("login", "user@example.test", 1))
                .isInstanceOf(RateLimitExceededException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("é".repeat(40))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("short")).isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> PasswordPolicy.validate("valid password 123")).doesNotThrowAnyException();
    }
}
