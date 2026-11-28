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

/** Live classroom quiz: a trainer runs it, people join from a phone without an account (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class LiveQuizIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void aClassAnswersWithoutAccountsAndSeesTheResults() {
        String trainer = signUp("FORMATEUR");
        Number courseId = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Direct " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number quizId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/quizzes", trainer, Map.of(
                "title", "Quiz en classe", "passingScore", 70, "maxAttempts", 3, "shuffleQuestions", false, "showCorrection", true,
                "questions", List.of(Map.of("text", "Les props sont-elles modifiables ?", "type", "SINGLE_CHOICE", "points", 1,
                        "choices", List.of(Map.of("text", "Oui", "correct", false), Map.of("text", "Non", "correct", true))))))
                .getBody().get("id");

        // Another trainer cannot run someone else's quiz
        assertThat(call(HttpMethod.POST, "/api/live/sessions", signUp("FORMATEUR"), Map.of("quizId", quizId)).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        Map<String, Object> session = call(HttpMethod.POST, "/api/live/sessions", trainer, Map.of("quizId", quizId)).getBody();
        String code = (String) session.get("code");
        assertThat(code).matches("\\d{6}");
        assertThat(session.get("state")).isEqualTo("LOBBY");

        // Two phones join without an account; the same nickname is made unique
        Map<String, Object> amira = call(HttpMethod.POST, "/api/live/play/" + code + "/join", null, Map.of("nickname", "Amira")).getBody();
        Map<String, Object> other = call(HttpMethod.POST, "/api/live/play/" + code + "/join", null, Map.of("nickname", " amira ")).getBody();
        assertThat(other.get("nickname")).isEqualTo("amira 2");
        assertThat(call(HttpMethod.POST, "/api/live/play/000000x/join", null, Map.of("nickname", "X")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        // First question: the phone does not see which answer is right
        call(HttpMethod.POST, "/api/live/sessions/" + code + "/next", trainer, null);
        Map<String, Object> view = play(code, amira);
        Map<String, Object> question = map(view.get("question"));
        assertThat(view.get("state")).isEqualTo("QUESTION");
        List<Object> choices = list(question.get("choices"));
        assertThat(map(choices.get(0)).get("correct")).isNull();
        Number right = (Number) map(choices.get(1)).get("id");
        Number wrong = (Number) map(choices.get(0)).get("id");

        answer(code, amira, right);
        answer(code, other, wrong);
        Map<String, Object> host = call(HttpMethod.GET, "/api/live/sessions/" + code, trainer, null).getBody();
        assertThat(host.get("answered")).isEqualTo(2);
        assertThat(list(host.get("participants"))).hasSize(2);

        // Revealed: everyone sees the counts and their own result; answers are closed
        call(HttpMethod.POST, "/api/live/sessions/" + code + "/reveal", trainer, null);
        Map<String, Object> revealed = play(code, amira);
        assertThat(revealed.get("myResult")).isEqualTo("CORRECT");
        assertThat(play(code, other).get("myResult")).isEqualTo("WRONG");
        assertThat(map(list(map(revealed.get("question")).get("choices")).get(1))).containsEntry("count", 1).containsEntry("correct", true);
        assertThat(answer(code, amira, right).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Last question passed: the session ends with a summary per question, never per person
        Map<String, Object> ended = call(HttpMethod.POST, "/api/live/sessions/" + code + "/next", trainer, null).getBody();
        assertThat(ended.get("state")).isEqualTo("ENDED");
        assertThat(map(list(ended.get("summary")).get(0))).containsEntry("answered", 2).containsEntry("correct", 1);
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> play(String code, Map<String, Object> participant) {
        return call(HttpMethod.GET, "/api/live/play/" + code + "?participantId=" + participant.get("participantId"), null, null).getBody();
    }

    private ResponseEntity<Map<String, Object>> answer(String code, Map<String, Object> participant, Number choiceId) {
        return call(HttpMethod.POST, "/api/live/play/" + code + "/answer", null,
                Map.of("participantId", participant.get("participantId"), "questionIndex", 0, "choiceIds", List.of(choiceId)));
    }

    private String signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Test", "lastName", role, "role", role);
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody().token();
    }

    private ResponseEntity<Map<String, Object>> call(HttpMethod method, String url, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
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
