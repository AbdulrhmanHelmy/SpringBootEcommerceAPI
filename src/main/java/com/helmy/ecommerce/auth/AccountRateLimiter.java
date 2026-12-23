package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.common.RateLimitExceededException;

import org.springframework.stereotype.Component;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

@Component
public class AccountRateLimiter {
    private static final int MAX_KEYS = 10_000;
    private final Map<String, Window> windows = new HashMap<>();
    private final Clock clock;

    public AccountRateLimiter() {
        this(Clock.systemUTC());
    }

    AccountRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean allow(String key, int limit) {
        long now = clock.instant().getEpochSecond();
        Window current = windows.get(key);
        if (current == null || now - current.startedAt() >= 60) {
            if (current == null && windows.size() >= MAX_KEYS) {
                windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt() >= 60);
                if (windows.size() >= MAX_KEYS) {
                    return false;
                }
            }
            windows.put(key, new Window(now, 1));
            return true;
        }
        if (current.count() >= limit) {
            return false;
        }
        windows.put(key, new Window(current.startedAt(), current.count() + 1));
        return true;
    }

    public void checkAccount(String action, String email, int limit) {
        if (!allow(action + ":" + TokenGenerator.digest(email), limit)) {
            throw new RateLimitExceededException();
        }
    }

    private record Window(long startedAt, int count) {
    }
}
