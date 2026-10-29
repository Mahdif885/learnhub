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

/** Progress on a real PostgreSQL (Docker required): lessons and a passed quiz bring a course to 100 %. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.seed.enabled=false")
class ProgressFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void lessonsAndQuizzesDriveCourseProgress() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        String outsider = signUp("APPRENANT");

        // Course: 2 lessons + 1 quiz = 3 items
        Map<String, Object> summary = map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Progress " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary"));
        Number courseId = (Number) summary.get("id");
        String slug = (String) summary.get("slug");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lesson1 = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Un")).getBody().get("id");
        Number lesson2 = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L2", "type", "TEXT", "content", "Deux")).getBody().get("id");
        Map<String, Object> quiz = call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/quizzes", trainer, Map.of(
                "title", "Q", "passingScore", 50, "shuffleQuestions", false, "showCorrection", true,
                "questions", List.of(Map.of("text", "1 + 1 ?", "type", "SINGLE_CHOICE", "points", 1,
                        "choices", List.of(Map.of("text", "2", "correct", true), Map.of("text", "3", "correct", false)))))).getBody();
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);

        // Not enrolled: progress is refused
        assertThat(call(HttpMethod.PUT, "/api/lessons/" + lesson1 + "/progress", outsider, Map.of("completed", true))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);
        Map<String, Object> progress = map(call(HttpMethod.GET, "/api/courses/" + slug, learner, null).getBody().get("progress"));
        assertThat(progress.get("percent")).isEqualTo(0.0);
        assertThat(progress.get("totalItems")).isEqualTo(3);
        assertThat(progress.get("resumeLessonId")).isEqualTo(lesson1.intValue());

        // Video position and time are stored without completing
        var saved = call(HttpMethod.PUT, "/api/lessons/" + lesson1 + "/progress", learner, Map.of("positionSeconds", 42, "secondsSpent", 30));
        assertThat(map(saved.getBody().get("lesson")).get("lastPositionSeconds")).isEqualTo(42);
        assertThat(map(saved.getBody().get("lesson")).get("completed")).isEqualTo(false);
        assertThat(map(call(HttpMethod.GET, "/api/lessons/" + lesson1, learner, null).getBody().get("progress")).get("lastPositionSeconds"))
                .isEqualTo(42);

        // Two lessons completed: 2 / 3
        call(HttpMethod.PUT, "/api/lessons/" + lesson1 + "/progress", learner, Map.of("completed", true));
        var second = call(HttpMethod.PUT, "/api/lessons/" + lesson2 + "/progress", learner, Map.of("completed", true));
        assertThat(map(second.getBody().get("course")).get("percent")).isEqualTo(66.7);

        // Passing the quiz completes the course
        Number quizId = (Number) quiz.get("id");
        Map<String, Object> attempt = call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getBody();
        Map<String, Object> question = map(list(attempt.get("questions")).get(0));
        Object right = list(question.get("choices")).stream().map(ProgressFlowIT::map)
                .filter(c -> "2".equals(c.get("text"))).findFirst().orElseThrow().get("id");
        call(HttpMethod.POST, "/api/attempts/" + attempt.get("id") + "/submit", learner,
                Map.of("answers", List.of(Map.of("questionId", question.get("id"), "choiceIds", List.of(right)))));

        progress = map(call(HttpMethod.GET, "/api/courses/" + slug, learner, null).getBody().get("progress"));
        assertThat(progress.get("percent")).isEqualTo(100.0);
        assertThat(progress.get("status")).isEqualTo("COMPLETED");
        assertThat(list(progress.get("passedQuizIds"))).containsExactly(quizId.intValue());

        // Unmarking a lesson lowers the percentage, but a finished course stays finished
        call(HttpMethod.PUT, "/api/lessons/" + lesson2 + "/progress", learner, Map.of("completed", false));
        ResponseEntity<List<Map<String, Object>>> mine = http.exchange("/api/me/enrollments", HttpMethod.GET,
                new HttpEntity<>(headers(learner)), new ParameterizedTypeReference<>() {});
        Map<String, Object> enrollment = mine.getBody().get(0);
        assertThat(enrollment.get("progressPercent")).isEqualTo(66.7);
        assertThat(enrollment.get("status")).isEqualTo("COMPLETED");
        assertThat(enrollment.get("resumeLessonId")).isEqualTo(lesson2.intValue());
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

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        return (List<Object>) value;
    }
}
