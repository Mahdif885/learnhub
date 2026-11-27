package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full course lifecycle through the HTTP API, on a real PostgreSQL (Docker required):
 * a trainer builds and publishes a course, a learner finds it, enrolls and opens a lesson.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.seed.enabled=false")
class CourseFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    private String trainer;
    private String otherTrainer;
    private String learner;

    @BeforeEach
    void accounts() {
        trainer = signUp("FORMATEUR");
        otherTrainer = signUp("FORMATEUR");
        learner = signUp("APPRENANT");
    }

    @Test
    void trainerBuildsPublishesAndLearnerFollows() {
        // Create a draft
        var course = call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Spring Boot pour débutants", "level", "BEGINNER", "shortDescription", "Les bases"));
        assertThat(course.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> summary = map(course.getBody().get("summary"));
        Number courseId = (Number) summary.get("id");
        String slug = (String) summary.get("slug");
        assertThat(slug).isEqualTo("spring-boot-pour-debutants");
        assertThat(summary.get("status")).isEqualTo("DRAFT");

        // Drafts are invisible in the catalog and to other users
        assertThat(catalogSlugs()).doesNotContain(slug);
        assertThat(call(HttpMethod.GET, "/api/courses/" + slug, learner, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // Publishing an empty course is refused
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // Module and two lessons
        var module = call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer, Map.of("title", "Démarrer"));
        Number moduleId = (Number) module.getBody().get("id");
        Number first = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "Installer Java", "type", "TEXT", "content", "Téléchargez le JDK 21.", "preview", true)).getBody().get("id");
        Number second = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "Premier projet", "type", "TEXT", "content", "Utilisez start.spring.io.")).getBody().get("id");

        // A video lesson without a file is rejected
        assertThat(call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "Vidéo", "type", "VIDEO")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Reorder: second lesson first
        var reordered = call(HttpMethod.PUT, "/api/trainer/modules/" + moduleId + "/lessons/order", trainer,
                Map.of("ids", List.of(second, first)));
        assertThat(reordered.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(map(list(reordered.getBody().get("lessons")).get(0)).get("title")).isEqualTo("Premier projet");

        // Another trainer cannot touch it
        assertThat(call(HttpMethod.PUT, "/api/trainer/modules/" + moduleId, otherTrainer, Map.of("title", "Piraté"))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Publish: now in the catalog
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(catalogSlugs()).contains(slug);

        // Learner: preview lesson is open, the other one needs enrollment
        assertThat(call(HttpMethod.GET, "/api/lessons/" + first, learner, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + second, learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Enroll (twice: idempotent)
        assertThat(call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/courses/" + slug, learner, null).getBody().get("enrolled")).isEqualTo(true);

        var lesson = call(HttpMethod.GET, "/api/lessons/" + second, learner, null);
        assertThat(lesson.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(lesson.getBody().get("content")).isEqualTo("Utilisez start.spring.io.");

        // Trainers cannot enroll, and a course with learners cannot be deleted
        assertThat(call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", otherTrainer, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.DELETE, "/api/trainer/courses/" + courseId, trainer, null).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // My courses
        ResponseEntity<List<Map<String, Object>>> mine = http.exchange("/api/me/enrollments", HttpMethod.GET,
                new HttpEntity<>(headers(learner)), new ParameterizedTypeReference<>() {});
        assertThat(mine.getBody()).hasSize(1);
    }

    @Test
    void invalidLevelFilterIsABadRequest() {
        assertThat(http.getForEntity("/api/courses?level=EXPERT", String.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // ------------------------------------------------------------------ helpers

    private String signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Test", "lastName", role, "role", role);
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

    private List<String> catalogSlugs() {
        Map<String, Object> page = http.exchange("/api/courses?size=50", HttpMethod.GET, null, JSON).getBody();
        return list(page.get("content")).stream().map(c -> (String) map(c).get("slug")).toList();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        return (List<Object>) value;
    }
}
