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

/** Quiz lifecycle on a real PostgreSQL (Docker required): authoring, attempts, grading, locking, results. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.seed.enabled=false")
class QuizFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void quizIsGradedInstantlyAndLockedOnceTaken() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");

        // Published course with one lesson and one module
        Number courseId = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Quiz test " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte"));
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);

        // Invalid quiz: single choice with two correct answers
        var invalid = quiz(List.of(question("SINGLE_CHOICE", 1, choice("A", true), choice("B", true))), 2);
        assertThat(call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/quizzes", trainer, invalid).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // Valid quiz: 1 + 2 points, 2 attempts
        var created = call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/quizzes", trainer, quiz(List.of(
                question("SINGLE_CHOICE", 1, choice("Paris", true), choice("Lyon", false)),
                question("MULTIPLE_CHOICE", 2, choice("Java", true), choice("Kotlin", true), choice("HTML", false))), 2));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Number quizId = (Number) created.getBody().get("id");

        // Not enrolled: cannot start
        assertThat(call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);

        // Start: correct answers are not sent to the browser
        var attempt = call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getBody();
        Number attemptId = (Number) attempt.get("id");
        List<Object> questions = list(attempt.get("questions"));
        assertThat(questions).hasSize(2);
        assertThat(map(list(map(questions.get(0)).get("choices")).get(0))).doesNotContainKey("correct");

        // Starting again resumes the same attempt
        assertThat(call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getBody().get("id"))
                .isEqualTo(attemptId);

        // Answer: Q1 right, Q2 incomplete -> 1 / 3 = 33.3 %
        Map<String, Object> q1 = map(questions.get(0));
        Map<String, Object> q2 = map(questions.get(1));
        Number paris = choiceId(q1, "Paris");
        Number java = choiceId(q2, "Java");
        var result = call(HttpMethod.POST, "/api/attempts/" + attemptId + "/submit", learner, Map.of("answers", List.of(
                Map.of("questionId", q1.get("id"), "choiceIds", List.of(paris)),
                Map.of("questionId", q2.get("id"), "choiceIds", List.of(java)))));
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> summary = map(result.getBody().get("attempt"));
        assertThat(summary.get("score")).isEqualTo(1.0);
        assertThat(summary.get("percentage")).isEqualTo(33.3);
        assertThat(summary.get("passed")).isEqualTo(false);

        // Correction shown: correct ids of Q2 are Java and Kotlin
        Map<String, Object> q2Result = map(list(result.getBody().get("questions")).stream()
                .filter(q -> map(q).get("id").equals(q2.get("id"))).findFirst().orElseThrow());
        assertThat(list(q2Result.get("correctChoiceIds"))).hasSize(2);

        // Submitting twice is refused
        assertThat(call(HttpMethod.POST, "/api/attempts/" + attemptId + "/submit", learner, Map.of("answers", List.of()))
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Questions are now locked, settings are not
        Map<String, Object> editor = call(HttpMethod.GET, "/api/trainer/quizzes/" + quizId, trainer, null).getBody();
        assertThat(editor.get("hasAttempts")).isEqualTo(true);
        var addQuestion = quiz(List.of(question("TRUE_FALSE", 1, choice("Vrai", true), choice("Faux", false))), 2);
        assertThat(call(HttpMethod.PUT, "/api/trainer/quizzes/" + quizId, trainer, addQuestion).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Second and last attempt: all right
        var second = call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getBody();
        Number kotlin = choiceId(q2, "Kotlin");
        var passed = call(HttpMethod.POST, "/api/attempts/" + second.get("id") + "/submit", learner, Map.of("answers", List.of(
                Map.of("questionId", q1.get("id"), "choiceIds", List.of(paris)),
                Map.of("questionId", q2.get("id"), "choiceIds", List.of(java, kotlin)))));
        assertThat(map(passed.getBody().get("attempt")).get("passed")).isEqualTo(true);

        // No attempts left
        assertThat(call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        Map<String, Object> info = call(HttpMethod.GET, "/api/quizzes/" + quizId, learner, null).getBody();
        assertThat(info.get("canStart")).isEqualTo(false);
        assertThat(info.get("bestPercentage")).isEqualTo(100.0);

        // Trainer results
        Map<String, Object> results = call(HttpMethod.GET, "/api/trainer/quizzes/" + quizId + "/results", trainer, null).getBody();
        assertThat(results.get("attemptCount")).isEqualTo(2);
        assertThat(results.get("passRate")).isEqualTo(100.0);

        // Question analysis: answers chosen over the two attempts (Java twice, Kotlin once, HTML never);
        // the discrimination index and the alerts wait for 6 graded attempts
        assertThat(results.get("analysisFrom")).isEqualTo(6);
        Map<String, Object> q2Stat = map(list(results.get("questions")).get(1));
        assertThat(q2Stat).containsEntry("type", "MULTIPLE_CHOICE").containsEntry("answers", 2).containsEntry("successRate", 50.0);
        assertThat(list(q2Stat.get("choices"))).extracting(c -> map(c).get("text") + " " + map(c).get("picked") + " " + map(c).get("correct"))
                .containsExactly("Java 2 true", "Kotlin 1 true", "HTML 0 false");
        assertThat(map(list(q2Stat.get("choices")).get(1))).containsEntry("share", 50.0);
        assertThat(q2Stat.get("discrimination")).isNull();
        assertThat(list(q2Stat.get("alerts"))).isEmpty();

        // Another learner cannot read this attempt
        String other = signUp("APPRENANT");
        assertThat(call(HttpMethod.GET, "/api/attempts/" + attemptId, other, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ------------------------------------------------------------------ helpers

    private static Map<String, Object> quiz(List<Map<String, Object>> questions, int maxAttempts) {
        return Map.of("title", "Quiz", "passingScore", 70, "maxAttempts", maxAttempts,
                "shuffleQuestions", false, "showCorrection", true, "questions", questions);
    }

    @SafeVarargs
    private static Map<String, Object> question(String type, double points, Map<String, Object>... choices) {
        return Map.of("text", "Question " + UUID.randomUUID(), "type", type, "points", points, "choices", List.of(choices));
    }

    private static Map<String, Object> choice(String text, boolean correct) {
        return Map.of("text", text, "correct", correct);
    }

    private static Number choiceId(Map<String, Object> question, String text) {
        return (Number) list(question.get("choices")).stream().map(QuizFlowIT::map)
                .filter(c -> text.equals(c.get("text"))).findFirst().orElseThrow().get("id");
    }

    private String signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Test", "lastName", role, "role", role);
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody().token();
    }

    private ResponseEntity<Map<String, Object>> call(HttpMethod method, String url, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return http.exchange(url, method, new HttpEntity<>(body, headers), JSON);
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
