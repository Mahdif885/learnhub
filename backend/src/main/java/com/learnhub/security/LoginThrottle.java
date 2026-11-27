package com.learnhub.security;

import com.learnhub.exception.ApiException;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing.
 *
 * <ul>
 *   <li>5 failed logins on one account within 15 minutes lock that account's login for 15 minutes.</li>
 *   <li>20 failed logins from one address within 15 minutes lock that address for 15 minutes (one attacker
 *       trying many accounts).</li>
 *   <li>A successful login clears the account's counter; so does a password reset.</li>
 * </ul>
 * Counters live in memory: enough for one backend instance, and they reset when it restarts.
 */
@Component
public class LoginThrottle {

    static final int MAX_PER_ACCOUNT = 5;
    static final int MAX_PER_ADDRESS = 20;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final Duration LOCK = Duration.ofMinutes(15);

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginThrottle() {
        this(Clock.systemUTC());
    }

    LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    /** Throws 429 while the account or the address is locked. */
    public void check(String email, String address) {
        Instant now = clock.instant();
        Instant until = later(lockedUntil(accountKey(email), now), lockedUntil(addressKey(address), now));
        if (until != null) {
            long minutes = Math.max(1, (Duration.between(now, until).toSeconds() + 59) / 60);
            throw new ApiException(Response.Status.TOO_MANY_REQUESTS,
                    "Trop de tentatives de connexion. Réessayez dans " + minutes + " minute" + (minutes > 1 ? "s" : "")
                            + ", ou réinitialisez votre mot de passe.");
        }
    }

    public void failed(String email, String address) {
        Instant now = clock.instant();
        record(accountKey(email), MAX_PER_ACCOUNT, now);
        if (address != null) {
            record(addressKey(address), MAX_PER_ADDRESS, now);
        }
        if (counters.size() > 10_000) {
            counters.entrySet().removeIf(e -> e.getValue().stale(now));
        }
    }

    public void succeeded(String email) {
        counters.remove(accountKey(email));
    }

    private void record(String key, int max, Instant now) {
        counters.compute(key, (k, counter) -> {
            Counter c = counter == null || now.isAfter(counter.windowStart.plus(WINDOW)) ? new Counter(now) : counter;
            c.failures++;
            if (c.failures >= max) {
                c.lockedUntil = now.plus(LOCK);
                c.failures = 0;
                c.windowStart = now;
            }
            return c;
        });
    }

    private Instant lockedUntil(String key, Instant now) {
        if (key == null) {
            return null;
        }
        Counter c = counters.get(key);
        return c != null && c.lockedUntil != null && now.isBefore(c.lockedUntil) ? c.lockedUntil : null;
    }

    private static Instant later(Instant a, Instant b) {
        if (a == null) {
            return b;
        }
        return b == null || a.isAfter(b) ? a : b;
    }

    private static String accountKey(String email) {
        return "account:" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    private static String addressKey(String address) {
        return address == null || address.isBlank() ? null : "address:" + address;
    }

    private static final class Counter {
        Instant windowStart;
        int failures;
        Instant lockedUntil;

        Counter(Instant windowStart) {
            this.windowStart = windowStart;
        }

        boolean stale(Instant now) {
            return now.isAfter(windowStart.plus(WINDOW)) && (lockedUntil == null || now.isAfter(lockedUntil));
        }
    }
}
