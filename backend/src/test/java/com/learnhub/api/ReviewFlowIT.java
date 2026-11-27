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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Course objectives, skills and reviews on a real PostgreSQL (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class ReviewFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void onlyLearnersWhoStartedTheCourseCanReviewIt() {
        String trainer = signUp("FORMATEUR", "Sami");
        String learner = signUp("APPRENANT", "Nour");
        String skill = "Kotlin" + UUID.randomUUID().toString().substring(0, 4);

        Map<String, Object> created = call(HttpMethod.POST, "/api/trainer/courses", trainer, Map.of(
                "title", "Avis " + UUID.randomUUID(), "level", "BEGINNER",
                "objectives", List.of("Écrire une fonction", "  ", "Tester son code"),
                "skills", List.of(skill, "Tests", "tests"))).getBody();
        Map<String, Object> summary = map(created.get("summary"));
        Number courseId = (Number) summary.get("id");
        String slug = (String) summary.get("slug");
        // Blank objectives and duplicate skills are dropped
        assertThat(created.get("objectives")).isEqualTo(List.of("Écrire une fonction", "Tester son code"));
        assertThat(created.get("skills")).isEqualTo(List.of(skill, "Tests"));

        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lesson = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L2", "type", "TEXT", "content", "Texte"));
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);

        // Skills are searchable in the catalog
        Map<String, Object> found = http.exchange("/api/courses?q=" + skill.toLowerCase(), HttpMethod.GET, null, JSON).getBody();
        assertThat(found.get("totalElements")).isEqualTo(1);

        // Anyone can read the reviews; nobody can write one without starting the course
        String path = "/api/courses/" + courseId + "/reviews";
        Map<String, Object> anonymous = http.exchange(path, HttpMethod.GET, null, JSON).getBody();
        assertThat(anonymous.get("count")).isEqualTo(0);
        assertThat(anonymous.get("average")).isNull();
        assertThat(anonymous.get("canReview")).isEqualTo(false);

        Map<String, Object> review = Map.of("rating", 4, "comment", "Clair et concret.");
        assertThat(call(HttpMethod.PUT, path + "/mine", learner, review).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);
        assertThat(call(HttpMethod.GET, path, learner, null).getBody().get("reason")).asString().contains("au moins une leçon");
        assertThat(call(HttpMethod.PUT, path + "/mine", learner, review).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        call(HttpMethod.PUT, "/api/lessons/" + lesson + "/progress", learner, Map.of("completed", true));
        assertThat(call(HttpMethod.PUT, path + "/mine", learner, review).getStatusCode()).isEqualTo(HttpStatus.OK);

        // Average, distribution, my review; the author is shown as first name and initial
        Map<String, Object> list = call(HttpMethod.GET, path, learner, null).getBody();
        assertThat(list.get("average")).isEqualTo(4.0);
        assertThat(list.get("distribution")).isEqualTo(List.of(0, 0, 0, 1, 0));
        assertThat(map(list.get("mine")).get("authorName")).isEqualTo("Nour A.");
        assertThat(map(list.get("mine")).get("mine")).isEqualTo(true);

        // Changing the review keeps one review; the rating appears on the course
        call(HttpMethod.PUT, path + "/mine", learner, Map.of("rating", 5));
        Map<String, Object> course = http.exchange("/api/courses/" + slug, HttpMethod.GET, null, JSON).getBody();
        assertThat(map(course.get("summary")).get("ratingAverage")).isEqualTo(5.0);
        assertThat(map(course.get("summary")).get("ratingCount")).isEqualTo(1);
        assertThat(map(course.get("trainerStats")).get("learners")).isEqualTo(1);

        // The trainer was told, and cannot review their own course
        List<Object> notifications = list(call(HttpMethod.GET, "/api/me/notifications", trainer, null).getBody().get("items"));
        assertThat(notifications.stream().map(n -> map(n).get("type"))).contains("REVIEW_CREATED");
        assertThat(call(HttpMethod.PUT, path + "/mine", trainer, review).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Invalid rating, then deletion
        assertThat(call(HttpMethod.PUT, path + "/mine", learner, Map.of("rating", 6)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.DELETE, path + "/mine", learner, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(http.exchange(path, HttpMethod.GET, null, JSON).getBody().get("count")).isEqualTo(0);
    }

    // ------------------------------------------------------------------ helpers

    private String signUp(String role, String firstName) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", firstName, "lastName", "Amri", "role", role);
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

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        return (List<Object>) value;
    }
}
