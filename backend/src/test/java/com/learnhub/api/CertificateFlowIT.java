package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import org.junit.jupiter.api.Test;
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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Certificates on a real PostgreSQL (Docker required). MinIO is not started: the PDF is then
 * generated on the fly, which is exactly the fallback this test also covers.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class CertificateFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void completingACourseIssuesAVerifiableCertificate() {
        String trainer = signUp("FORMATEUR", "Sami");
        String learner = signUp("APPRENANT", "Nour");
        String other = signUp("APPRENANT", "Ali");

        Map<String, Object> summary = map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Certif " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary"));
        Number courseId = (Number) summary.get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lesson = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);

        // No certificate before the end
        assertThat(certificates(learner)).isEmpty();

        call(HttpMethod.PUT, "/api/lessons/" + lesson + "/progress", learner, Map.of("completed", true));
        List<Map<String, Object>> mine = certificates(learner);
        assertThat(mine).hasSize(1);
        String code = (String) mine.get(0).get("code");
        assertThat(code).matches("LH-\\d{4}-[A-Z2-9]{8}");
        assertThat(mine.get(0).get("finalScore")).isNull(); // course without quiz

        // The learner downloads a real PDF; another learner cannot
        ResponseEntity<byte[]> pdf = http.exchange("/api/certificates/" + code + "/pdf", HttpMethod.GET,
                new HttpEntity<>(headers(learner)), byte[].class);
        assertThat(pdf.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(new String(pdf.getBody(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(http.exchange("/api/certificates/" + code + "/pdf", HttpMethod.GET,
                new HttpEntity<>(headers(other)), byte[].class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // Anyone can verify it, without an account, case-insensitively
        ResponseEntity<Map<String, Object>> verified = http.exchange("/api/certificates/verify/" + code.toLowerCase(),
                HttpMethod.GET, null, JSON);
        assertThat(verified.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(verified.getBody().get("learnerName")).isEqualTo("Nour APPRENANT");
        assertThat(http.exchange("/api/certificates/verify/LH-2026-AAAAAAAA", HttpMethod.GET, null, JSON).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        // Issuing is idempotent
        assertThat(certificates(learner)).hasSize(1);
    }

    // ------------------------------------------------------------------ helpers

    private List<Map<String, Object>> certificates(String token) {
        return http.exchange("/api/me/certificates", HttpMethod.GET, new HttpEntity<>(headers(token)),
                new ParameterizedTypeReference<List<Map<String, Object>>>() {}).getBody();
    }

    private String signUp(String role, String firstName) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", firstName, "lastName", role, "role", role);
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody().token();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private ResponseEntity<Map<String, Object>> call(HttpMethod method, String url, String token, Object body) {
        return http.exchange(url, method, new HttpEntity<>(body, headers(token)), JSON);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
