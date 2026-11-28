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

/** Lesson notes and similar courses (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class LearningExtrasIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void notesArePrivateAndFollowTheProgramme() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        String other = signUp("APPRENANT");
        Map<String, Object> course = course(trainer, "Notes " + UUID.randomUUID(), List.of("SQL"));
        Number courseId = (Number) map(course.get("summary")).get("id");
        List<Object> lessons = list(map(list(course.get("modules")).get(0)).get("lessons"));
        Number first = (Number) map(lessons.get(0)).get("id");
        Number second = (Number) map(lessons.get(1)).get("id");

        // Not enrolled: the lesson is closed, so is its note
        assertThat(call(HttpMethod.GET, "/api/lessons/" + second + "/note", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + second + "/study-aid", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", other, null);

        // Revision material: none yet, and a lesson this short cannot have any
        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/study-aid", learner, null).getBody())
                .containsEntry("available", false).containsEntry("canGenerate", false);
        assertThat(call(HttpMethod.POST, "/api/lessons/" + first + "/study-aid", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/note", learner, null).getBody()).containsEntry("content", "");
        call(HttpMethod.PUT, "/api/lessons/" + second + "/note", learner, Map.of("content", "[02:15] revoir les jointures"));
        Map<String, Object> saved = call(HttpMethod.PUT, "/api/lessons/" + first + "/note", learner, Map.of("content", "  Clé primaire = unique  ")).getBody();
        assertThat(saved).containsEntry("content", "Clé primaire = unique");
        assertThat(saved.get("updatedAt")).isNotNull();

        // Programme order, and private
        List<Map<String, Object>> mine = http.exchange("/api/me/notes?courseId=" + courseId, HttpMethod.GET,
                new HttpEntity<>(headers(learner)), LIST).getBody();
        assertThat(mine).extracting(n -> n.get("lessonId")).containsExactly(first.intValue(), second.intValue());
        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/note", other, null).getBody()).containsEntry("content", "");

        // Blank deletes
        call(HttpMethod.PUT, "/api/lessons/" + first + "/note", learner, Map.of("content", " "));
        assertThat(http.exchange("/api/me/notes?courseId=" + courseId, HttpMethod.GET, new HttpEntity<>(headers(learner)), LIST)
                .getBody()).hasSize(1);
    }

    @Test
    void similarCoursesShareSkills() {
        String trainer = signUp("FORMATEUR");
        String tag = UUID.randomUUID().toString().substring(0, 6);
        Map<String, Object> sql = course(trainer, "SQL " + tag, List.of("SQL" + tag, "Jointures" + tag));
        course(trainer, "Postgres " + tag, List.of("SQL" + tag, "Jointures" + tag));
        course(trainer, "Python " + tag, List.of("SQL" + tag));
        course(trainer, "Design " + tag, List.of("Figma" + tag));

        String slug = (String) map(sql.get("summary")).get("slug");
        List<Map<String, Object>> related = http.exchange("/api/courses/" + slug + "/related", HttpMethod.GET, null, LIST).getBody();
        assertThat(related).extracting(c -> c.get("title")).startsWith("Postgres " + tag, "Python " + tag)
                .doesNotContain("SQL " + tag);
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> course(String trainer, String title, List<String> skills) {
        Map<String, Object> created = call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", title, "level", "BEGINNER", "skills", skills)).getBody();
        Number id = (Number) map(created.get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + id + "/modules", trainer, Map.of("title", "M")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L1", "type", "TEXT", "content", "x"));
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L2", "type", "TEXT", "content", "y"));
        call(HttpMethod.POST, "/api/trainer/courses/" + id + "/publish", trainer, null);
        return call(HttpMethod.GET, "/api/trainer/courses/" + id, trainer, null).getBody();
    }

    private String signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Nour", "lastName", "Amri", "role", role);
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
