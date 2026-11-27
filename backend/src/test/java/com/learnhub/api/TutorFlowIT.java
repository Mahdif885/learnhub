package com.learnhub.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.dto.AuthResponse;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AI tutor on a real PostgreSQL (Docker required), with the Claude provider pointed at a fake Claude API
 * that streams a fixed answer:
 * no API key and no cost. Checks the access rules, the quiz guard, the content sent to the model
 * and that the streamed answer is saved.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TutorFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    /** Request bodies received by the fake Claude API. */
    static final List<String> requests = new CopyOnWriteArrayList<>();
    static final HttpServer fakeClaude = startFakeClaude();

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};

    @DynamicPropertySource
    static void tutorProperties(DynamicPropertyRegistry registry) {
        registry.add("app.seed.enabled", () -> "false");
        registry.add("app.minio.endpoint", () -> "http://localhost:1");
        registry.add("app.tutor.provider", () -> "claude");
        registry.add("app.tutor.api-key", () -> "test-key");
        registry.add("app.tutor.base-url", () -> "http://localhost:" + fakeClaude.getAddress().getPort());
    }

    @AfterAll
    static void stopFakeClaude() {
        fakeClaude.stop(0);
    }

    @Autowired
    TestRestTemplate http;

    @Test
    void enrolledLearnerGetsAnAnswerFromTheCourseContent() throws Exception {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");

        Number courseId = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Tuteur " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lessonId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "Les props", "type", "TEXT", "content", "Les props sont en lecture seule.")).getBody().get("id");
        Number quizId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/quizzes", trainer, Map.of(
                "title", "Quiz", "passingScore", 70, "maxAttempts", 3, "shuffleQuestions", false, "showCorrection", true,
                "questions", List.of(Map.of("text", "Question confidentielle ?", "type", "SINGLE_CHOICE", "points", 1,
                        "choices", List.of(Map.of("text", "Réponse A", "correct", true), Map.of("text", "Réponse B", "correct", false))))))
                .getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);

        assertThat(http.getForEntity("/api/tutor/status", String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET, "/api/tutor/status", learner, null).getBody().get("enabled")).isEqualTo(true);

        // Not enrolled: refused
        String path = "/api/tutor/courses/" + courseId + "/messages";
        assertThat(call(HttpMethod.POST, path, learner, Map.of("question", "Bonjour")).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);

        // Empty question, or a lesson of another course: refused
        assertThat(call(HttpMethod.POST, path, learner, Map.of("question", " ")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.POST, path, learner, Map.of("question", "Et ça ?", "lessonId", 999_999)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        // Ask: accepted at once, the answer is written in the background then saved
        ResponseEntity<Map<String, Object>> accepted = call(HttpMethod.POST, path, learner,
                Map.of("question", "Pourquoi les props ne changent pas ?", "lessonId", lessonId));
        assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(accepted.getBody().get("replyId")).isNotNull();

        List<Map<String, Object>> conversation = waitForMessages(path, learner, 2);
        assertThat(conversation.get(0).get("role")).isEqualTo("USER");
        assertThat(conversation.get(1).get("role")).isEqualTo("ASSISTANT");
        assertThat(conversation.get(1).get("content")).isEqualTo("Les props sont **en lecture seule**.");

        // What the model received: the lesson content and the open lesson, never the quiz questions
        JsonNode sent = new ObjectMapper().readTree(requests.getLast());
        String system = sent.get("system").toString();
        assertThat(system).contains("Les props sont en lecture seule.", "Quiz : Quiz", "cache_control");
        assertThat(system).doesNotContain("Question confidentielle", "Réponse A");
        assertThat(sent.get("messages").get(0).get("content").asText())
                .startsWith("[Leçon ouverte : « Les props »]").endsWith("Pourquoi les props ne changent pas ?");

        // During a quiz, the tutor is off
        call(HttpMethod.POST, "/api/quizzes/" + quizId + "/attempts", learner, null);
        assertThat(call(HttpMethod.POST, path, learner, Map.of("question", "La réponse du quiz ?")).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        // Another learner does not see this conversation; the learner can clear it
        String other = signUp("APPRENANT");
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", other, null);
        assertThat(messages(path, other)).isEmpty();
        assertThat(call(HttpMethod.DELETE, path, learner, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(messages(path, learner)).isEmpty();
    }

    // ------------------------------------------------------------------ fake Claude API

    private static HttpServer startFakeClaude() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/v1/messages", exchange -> {
                requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                boolean authorized = "test-key".equals(exchange.getRequestHeaders().getFirst("x-api-key"))
                        && exchange.getRequestHeaders().getFirst("anthropic-version") != null;
                if (!authorized) {
                    exchange.sendResponseHeaders(401, -1);
                    exchange.close();
                    return;
                }
                exchange.getResponseHeaders().add("content-type", "text/event-stream");
                exchange.sendResponseHeaders(200, 0);
                try (OutputStream out = exchange.getResponseBody()) {
                    for (String event : List.of(
                            "{\"type\":\"message_start\",\"message\":{\"usage\":{\"input_tokens\":50,\"output_tokens\":1}}}",
                            "{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"Les props sont \"}}",
                            "{\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"**en lecture seule**.\"}}",
                            "{\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\"},\"usage\":{\"output_tokens\":9}}",
                            "{\"type\":\"message_stop\"}")) {
                        out.write(("data: " + event + "\n\n").getBytes(StandardCharsets.UTF_8));
                        out.flush();
                    }
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private List<Map<String, Object>> waitForMessages(String path, String token, int count) throws InterruptedException {
        Instant end = Instant.now().plus(Duration.ofSeconds(10));
        List<Map<String, Object>> found = messages(path, token);
        while (found.size() < count && Instant.now().isBefore(end)) {
            Thread.sleep(100);
            found = messages(path, token);
        }
        assertThat(found).hasSize(count);
        return found;
    }

    private List<Map<String, Object>> messages(String path, String token) {
        return http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers(token)), LIST).getBody();
    }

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
}
