package com.learnhub.payment;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class StripeSignatureTest {

    private static final String SECRET = "whsec_test_secret";
    private static final String BODY = "{\"id\":\"evt_1\",\"type\":\"checkout.session.completed\"}";

    @Test
    void acceptsAValidRecentSignature() {
        Instant now = Instant.ofEpochSecond(1_800_000_000L);
        String header = "t=" + now.getEpochSecond() + ",v1=" + StripeSignature.sign(now.getEpochSecond() + "." + BODY, SECRET);
        assertThat(StripeSignature.isValid(BODY, header, SECRET, now)).isTrue();
        // Several signatures (secret rotation): one valid is enough
        assertThat(StripeSignature.isValid(BODY, header + ",v1=deadbeef", SECRET, now)).isTrue();
    }

    @Test
    void rejectsTamperingWrongSecretReplayAndGarbage() {
        Instant now = Instant.ofEpochSecond(1_800_000_000L);
        String header = "t=" + now.getEpochSecond() + ",v1=" + StripeSignature.sign(now.getEpochSecond() + "." + BODY, SECRET);

        assertThat(StripeSignature.isValid(BODY.replace("evt_1", "evt_2"), header, SECRET, now)).isFalse();
        assertThat(StripeSignature.isValid(BODY, header, "whsec_other", now)).isFalse();
        assertThat(StripeSignature.isValid(BODY, header, SECRET, now.plusSeconds(StripeSignature.TOLERANCE_SECONDS + 1))).isFalse();
        assertThat(StripeSignature.isValid(BODY, "t=abc,v1=00", SECRET, now)).isFalse();
        assertThat(StripeSignature.isValid(BODY, null, SECRET, now)).isFalse();
        assertThat(StripeSignature.isValid(BODY, header, "", now)).isFalse(); // webhook not configured
    }
}
