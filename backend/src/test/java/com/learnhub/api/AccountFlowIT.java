package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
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
import org.springframework.http.HttpHeaders;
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

/** Profile, password change, forgotten password, e-mail verification, login limit (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1",
        "app.mail.public-url=http://app.test"})
class AccountFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    TestRestTemplate http;

    @MockitoBean
    MailService mail;

    @Test
    void verificationLinkConfirmsTheAddress() {
        String email = "nour-" + UUID.randomUUID() + "@test.tn";
        String token = register(email);
        assertThat(get("/api/auth/me", token).getBody()).containsEntry("emailVerified", false);

        String link = lastEmail().text();
        assertThat(link).contains("http://app.test/verify-email?token=");
        // Resending right away is limited
        assertThat(post("/api/me/verification-email", token, null).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        assertThat(post("/api/auth/verify-email", null, Map.of("token", "nope")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<Map<String, Object>> verified = post("/api/auth/verify-email", null, Map.of("token", token(link)));
        assertThat(verified.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(map(verified.getBody().get("user"))).containsEntry("emailVerified", true);
        assertThat(verified.getBody().get("token")).isNotNull();
        // A link works once
        assertThat(post("/api/auth/verify-email", null, Map.of("token", token(link))).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/me/verification-email", token, null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void profileAndPasswordChangeSignOutOtherSessions() {
        String email = "sami-" + UUID.randomUUID() + "@test.tn";
        String first = register(email);
        String second = login(email, "Secret123").token();

        Map<String, Object> profile = put("/api/me/profile", first,
                Map.of("firstName", " Sami ", "lastName", "Ben Ali", "bio", "Formateur Java.")).getBody();
        assertThat(profile).containsEntry("firstName", "Sami").containsEntry("bio", "Formateur Java.");

        assertThat(put("/api/me/password", first, Map.of("currentPassword", "wrong123", "newPassword", "Nouveau123"))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(put("/api/me/password", first, Map.of("currentPassword", "Secret123", "newPassword", "court"))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<Map<String, Object>> changed = put("/api/me/password", first,
                Map.of("currentPassword", "Secret123", "newPassword", "Nouveau123"));
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.OK);
        String fresh = (String) changed.getBody().get("token");

        // Old tokens no longer work, the new one does
        assertThat(get("/api/auth/me", second).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(get("/api/auth/me", first).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(get("/api/auth/me", fresh).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(lastEmail().subject()).contains("mot de passe a été modifié");
        assertThat(login(email, "Nouveau123")).isNotNull();
    }

    @Test
    void forgottenPasswordByEmailedLink() {
        String email = "rim-" + UUID.randomUUID() + "@test.tn";
        register(email);
        clearInvocations(mail);

        // Unknown address: same answer, no e-mail
        assertThat(post("/api/auth/forgot-password", null, Map.of("email", "nobody-" + UUID.randomUUID() + "@test.tn"))
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(mail, never()).send(any());

        assertThat(post("/api/auth/forgot-password", null, Map.of("email", email.toUpperCase())).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        String link = lastEmail().text();
        assertThat(link).contains("http://app.test/reset-password?token=");

        assertThat(post("/api/auth/reset-password", null, Map.of("token", token(link), "password", "abc")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/auth/reset-password", null, Map.of("token", token(link), "password", "Reprise2026")).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(post("/api/auth/reset-password", null, Map.of("token", token(link), "password", "Encore2026")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        AuthResponse back = login(email, "Reprise2026");
        // The link proved the address
        assertThat(back.user().emailVerified()).isTrue();
    }

    @Test
    void repeatedWrongPasswordsLockTheAccount() {
        String email = "yassine-" + UUID.randomUUID() + "@test.tn";
        register(email);
        for (int i = 0; i < 5; i++) {
            assertThat(loginStatus(email, "Mauvais123")).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
        // Even the right password is refused while locked
        assertThat(loginStatus(email, "Secret123")).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    // ------------------------------------------------------------------ helpers

    private Email lastEmail() {
        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(mail, atLeastOnce()).send(captor.capture());
        List<Email> all = captor.getAllValues();
        return all.get(all.size() - 1);
    }

    private static String token(String text) {
        Matcher m = TOKEN.matcher(text);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private String register(String email) {
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Nour", "lastName", "Amri", "role", "APPRENANT");
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody().token();
    }

    private AuthResponse login(String email, String password) {
        return http.postForEntity("/api/auth/login", Map.of("email", email, "password", password), AuthResponse.class).getBody();
    }

    private HttpStatus loginStatus(String email, String password) {
        return HttpStatus.valueOf(http.postForEntity("/api/auth/login", Map.of("email", email, "password", password), String.class)
                .getStatusCode().value());
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private ResponseEntity<Map<String, Object>> get(String url, String token) {
        return http.exchange(url, HttpMethod.GET, new HttpEntity<>(headers(token)), JSON);
    }

    private ResponseEntity<Map<String, Object>> post(String url, String token, Object body) {
        return http.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers(token)), JSON);
    }

    private ResponseEntity<Map<String, Object>> put(String url, String token, Object body) {
        return http.exchange(url, HttpMethod.PUT, new HttpEntity<>(body, headers(token)), JSON);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
