package com.learnhub.security;

import com.learnhub.config.AppProperties;
import com.learnhub.domain.Role;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
            Base64.getEncoder().encodeToString("a-test-secret-that-is-long-enough-for-hs256!".getBytes());

    private JwtService service(String secret, long minutes) {
        return new JwtService(new AppProperties(new AppProperties.Jwt(secret, minutes), null, null, null, null, null, null, null, null));
    }

    private final AppUserPrincipal user = new AppUserPrincipal(42L, "learner@test.tn", "hash", Role.APPRENANT, true);

    @Test
    void issuedTokenIsValidAndCarriesTheEmail() {
        JwtService jwt = service(SECRET, 60);
        String token = jwt.issue(user).token();

        assertThat(jwt.validateAndGetSubject(token)).contains("learner@test.tn");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = service(SECRET, 60);
        String token = jwt.issue(user).token();
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThat(jwt.validateAndGetSubject(tampered)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String otherSecret = Base64.getEncoder().encodeToString("another-secret-that-is-long-enough-for-hs256".getBytes());
        String token = service(otherSecret, 60).issue(user).token();

        assertThat(service(SECRET, 60).validateAndGetSubject(token)).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = service(SECRET, -1);
        String token = jwt.issue(user).token();

        assertThat(jwt.validateAndGetSubject(token)).isEmpty();
    }

    @Test
    void garbageIsRejected() {
        assertThat(service(SECRET, 60).validateAndGetSubject("not-a-jwt")).isEmpty();
    }
}
