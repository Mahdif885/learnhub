package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.UserDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of the auth API against a real PostgreSQL started by Testcontainers (Docker required).
 * Run with: mvn verify
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.seed.enabled=false")
class AuthResourceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate http;

    @Test
    void publicStatsNeedNoAccount() {
        ResponseEntity<Map> stats = http.getForEntity("/api/public/stats", Map.class);
        assertThat(stats.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(stats.getBody()).containsKeys("publishedCourses", "learners", "trainers", "certificates");
    }

    @Test
    void registerLoginAndReadProfile() {
        var register = Map.of("email", "Nour@Test.tn", "password", "Secret123",
                "firstName", "Nour", "lastName", "Haddad", "role", "APPRENANT");
        ResponseEntity<AuthResponse> created = http.postForEntity("/api/auth/register", register, AuthResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().user().email()).isEqualTo("nour@test.tn");

        ResponseEntity<AuthResponse> login = http.postForEntity("/api/auth/login",
                Map.of("email", "nour@test.tn", "password", "Secret123"), AuthResponse.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = login.getBody().token();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        ResponseEntity<UserDto> me = http.exchange("/api/auth/me", HttpMethod.GET, new HttpEntity<>(headers), UserDto.class);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody().firstName()).isEqualTo("Nour");
    }

    @Test
    void wrongPasswordIsUnauthorized() {
        ResponseEntity<String> response = http.postForEntity("/api/auth/login",
                Map.of("email", "nobody@test.tn", "password", "whatever1"), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() {
        var register = Map.of("email", "not-an-email", "password", "short",
                "firstName", "", "lastName", "X", "role", "APPRENANT");
        ResponseEntity<ErrorBody> response = http.postForEntity("/api/auth/register", register, ErrorBody.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().fieldErrors()).containsKeys("email", "password", "firstName");
    }

    @Test
    void adminSignUpIsForbidden() {
        var register = Map.of("email", "hacker@test.tn", "password", "Secret123",
                "firstName", "H", "lastName", "X", "role", "ADMIN");
        ResponseEntity<String> response = http.postForEntity("/api/auth/register", register, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void protectedEndpointWithoutTokenIsUnauthorized() {
        assertThat(http.getForEntity("/api/auth/me", String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void learnerCannotUploadMedia() {
        http.postForEntity("/api/auth/register", Map.of("email", "learner2@test.tn", "password", "Secret123",
                "firstName", "L", "lastName", "Two", "role", "APPRENANT"), AuthResponse.class);
        String token = http.postForEntity("/api/auth/login",
                Map.of("email", "learner2@test.tn", "password", "Secret123"), AuthResponse.class).getBody().token();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA);
        var form = new org.springframework.util.LinkedMultiValueMap<String, Object>();
        form.add("file", new org.springframework.core.io.ByteArrayResource("x".getBytes()) {
            @Override
            public String getFilename() {
                return "a.pdf";
            }
        });
        ResponseEntity<String> response = http.exchange("/api/media", HttpMethod.POST, new HttpEntity<>(form, headers), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    record ErrorBody(int status, String message, Map<String, String> fieldErrors) {}
}
