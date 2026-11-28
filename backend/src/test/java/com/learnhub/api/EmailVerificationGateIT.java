package com.learnhub.api;

import com.learnhub.mail.Email;
import com.learnhub.mail.MailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;

/** With REQUIRE_EMAIL_VERIFICATION, a new account logs in only after clicking the e-mailed link (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1",
        "app.mail.require-verification=true"})
class EmailVerificationGateIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @MockitoBean
    MailService mail;

    @Test
    void signUpThenConfirmThenLogIn() {
        String email = "gate-" + UUID.randomUUID() + "@test.tn";
        Map<String, Object> signUp = post("/api/auth/register", Map.of("email", email, "password", "Secret123",
                "firstName", "Nour", "lastName", "Amri", "role", "APPRENANT")).getBody();
        // No session until the address is confirmed
        assertThat(signUp).containsEntry("verificationRequired", true).containsEntry("token", null);

        ResponseEntity<Map<String, Object>> refused = post("/api/auth/login", Map.of("email", email, "password", "Secret123"));
        assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(refused.getBody()).containsEntry("error", "EMAIL_NOT_VERIFIED");
        // A wrong password still says "wrong password", not "unconfirmed"
        assertThat(post("/api/auth/login", Map.of("email", email, "password", "Mauvais123")).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);

        // Resend: limited to one a minute, and silent for unknown addresses
        clearInvocations(mail);
        assertThat(post("/api/auth/resend-verification", Map.of("email", email)).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(post("/api/auth/resend-verification", Map.of("email", "nobody-" + UUID.randomUUID() + "@test.tn"))
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(mail, never()).send(any());

        String link = lastEmail().text();
        Matcher token = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(link);
        assertThat(token.find()).isTrue();
        assertThat(post("/api/auth/verify-email", Map.of("token", token.group(1))).getStatusCode()).isEqualTo(HttpStatus.OK);

        Map<String, Object> session = post("/api/auth/login", Map.of("email", email, "password", "Secret123")).getBody();
        assertThat(session.get("token")).isNotNull();
        assertThat(session).containsEntry("verificationRequired", false);
    }

    private Email lastEmail() {
        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(mail, atLeastOnce()).send(captor.capture());
        List<Email> all = captor.getAllValues();
        return all.get(all.size() - 1);
    }

    private ResponseEntity<Map<String, Object>> post(String url, Object body) {
        return http.exchange(url, HttpMethod.POST, new HttpEntity<>(body), JSON);
    }
}
