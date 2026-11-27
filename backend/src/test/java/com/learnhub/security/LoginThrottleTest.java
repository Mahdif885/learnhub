package com.learnhub.security;

import com.learnhub.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginThrottleTest {

    private Instant now = Instant.parse("2026-11-27T10:00:00Z");
    private final LoginThrottle throttle = new LoginThrottle(new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    });

    @Test
    void locksAnAccountAfterFiveFailuresThenUnlocksAfterFifteenMinutes() {
        for (int i = 0; i < 4; i++) {
            throttle.failed("Nour@Test.tn", "1.1.1.1");
        }
        assertThatCode(() -> throttle.check("nour@test.tn", "2.2.2.2")).doesNotThrowAnyException();
        throttle.failed("nour@test.tn", "1.1.1.1");

        // Locked whatever the address, with the remaining time in the message
        assertThatThrownBy(() -> throttle.check("nour@test.tn", "3.3.3.3"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("15 minutes");
        // Another account is not affected
        assertThatCode(() -> throttle.check("rim@test.tn", "3.3.3.3")).doesNotThrowAnyException();

        now = now.plus(Duration.ofMinutes(14));
        assertThatThrownBy(() -> throttle.check("nour@test.tn", null)).hasMessageContaining("1 minute");
        now = now.plus(Duration.ofMinutes(2));
        assertThatCode(() -> throttle.check("nour@test.tn", null)).doesNotThrowAnyException();
    }

    @Test
    void failuresOutsideTheWindowDoNotAddUp() {
        for (int i = 0; i < 4; i++) {
            throttle.failed("a@test.tn", null);
        }
        now = now.plus(Duration.ofMinutes(16));
        throttle.failed("a@test.tn", null);
        assertThatCode(() -> throttle.check("a@test.tn", null)).doesNotThrowAnyException();
    }

    @Test
    void successClearsTheAccountCounter() {
        for (int i = 0; i < 4; i++) {
            throttle.failed("a@test.tn", null);
        }
        throttle.succeeded("a@test.tn");
        throttle.failed("a@test.tn", null);
        assertThatCode(() -> throttle.check("a@test.tn", null)).doesNotThrowAnyException();
    }

    @Test
    void locksAnAddressTryingManyAccounts() {
        for (int i = 0; i < 20; i++) {
            throttle.failed("user" + i + "@test.tn", "6.6.6.6");
        }
        assertThat(catchStatus(() -> throttle.check("new@test.tn", "6.6.6.6"))).isEqualTo(429);
        assertThatCode(() -> throttle.check("new@test.tn", "7.7.7.7")).doesNotThrowAnyException();
    }

    private static int catchStatus(Runnable action) {
        try {
            action.run();
            return 200;
        } catch (ApiException e) {
            return e.getStatus().getStatusCode();
        }
    }
}
