package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.qa.QaEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Lesson questions and answers, with the live channel, on a real PostgreSQL (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class QaFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @LocalServerPort
    int port;

    @Test
    void learnersAskTrainerAnswersEveryoneSeesItLive() throws Exception {
        String trainer = signUp("FORMATEUR", "Sami");
        String asker = signUp("APPRENANT", "Nour");
        String other = signUp("APPRENANT", "Yassine");
        String outsider = signUp("APPRENANT", "Rim");

        Number courseId = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "QR " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lessonId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "Les jointures", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", asker, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", other, null);
        String questions = "/api/lessons/" + lessonId + "/questions";

        // Not enrolled: the lesson, hence its questions, are closed
        assertThat(call(HttpMethod.GET, questions, outsider, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // The other learner watches the lesson live
        BlockingQueue<QaEvent> events = new LinkedBlockingQueue<>();
        StompSession session = connect(other);
        session.subscribe("/topic/lessons/" + lessonId + "/questions", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return QaEvent.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                events.add((QaEvent) payload);
            }
        });
        Thread.sleep(300); // let the subscription reach the broker

        // Ask
        assertThat(call(HttpMethod.POST, questions, asker, Map.of("title", " ", "body", "x")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<Map<String, Object>> asked = call(HttpMethod.POST, questions, asker,
                Map.of("title", "LEFT JOIN ou INNER JOIN ?", "body", "Quand utiliser l'un plutôt que l'autre ?"));
        assertThat(asked.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Number questionId = (Number) asked.getBody().get("id");
        assertThat(map(asked.getBody().get("author")).get("name")).isEqualTo("Nour A.");
        QaEvent created = events.poll(5, TimeUnit.SECONDS);
        assertThat(created).isNotNull();
        assertThat(created.type()).isEqualTo("QUESTION_CREATED");
        assertThat(created.questionId()).isEqualTo(questionId.longValue());

        // The trainer is notified
        assertThat(types(trainer)).contains("QUESTION_ASKED");

        // Another learner has the same question; not on your own question
        Map<String, Object> vote = call(HttpMethod.POST, "/api/questions/" + questionId + "/vote", other, null).getBody();
        assertThat(vote).containsEntry("votes", 1).containsEntry("voted", true);
        assertThat(call(HttpMethod.POST, "/api/questions/" + questionId + "/vote", asker, null).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(events.poll(5, TimeUnit.SECONDS).type()).isEqualTo("VOTED");

        // The trainer answers: badge, notification to the author, live event
        ResponseEntity<Map<String, Object>> answered = call(HttpMethod.POST, "/api/questions/" + questionId + "/answers", trainer,
                Map.of("body", "INNER JOIN garde les lignes qui correspondent des deux côtés."));
        assertThat(answered.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Number answerId = (Number) answered.getBody().get("id");
        assertThat(map(answered.getBody().get("author"))).containsEntry("badge", "TRAINER").containsEntry("name", "Sami Amri");
        assertThat(events.poll(5, TimeUnit.SECONDS).type()).isEqualTo("ANSWER_CREATED");
        assertThat(types(asker)).contains("QUESTION_ANSWERED");

        // Only the author or the trainer marks the solution
        assertThat(call(HttpMethod.POST, "/api/questions/" + questionId + "/answers/" + answerId + "/accept", other, null)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        Map<String, Object> accepted = call(HttpMethod.POST, "/api/questions/" + questionId + "/answers/" + answerId + "/accept",
                asker, null).getBody();
        assertThat(accepted).containsEntry("resolved", true).containsEntry("answeredByTrainer", true);

        // As seen by the other learner
        Map<String, Object> listed = call(HttpMethod.GET, questions, other, null).getBody();
        assertThat(listed).containsEntry("canAsk", true).containsEntry("canModerate", false);
        Map<String, Object> question = map(list(listed.get("items")).get(0));
        assertThat(question).containsEntry("votes", 1).containsEntry("voted", true).containsEntry("mine", false)
                .containsEntry("canDelete", false);
        assertThat(map(list(question.get("answers")).get(0))).containsEntry("accepted", true);

        // Trainer inbox: answered
        assertThat(map(inbox(trainer, "").get(0))).containsEntry("answered", true).containsEntry("answerCount", 1);
        assertThat(inbox(trainer, "?unanswered=true")).isEmpty();
        assertThat(http.exchange("/api/questions/inbox", HttpMethod.GET, new HttpEntity<>(headers(asker)), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Moderation: a learner cannot delete someone else's post, the trainer can
        assertThat(call(HttpMethod.DELETE, "/api/questions/" + questionId, other, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.DELETE, "/api/questions/" + questionId, trainer, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(list(call(HttpMethod.GET, questions, asker, null).getBody().get("items"))).isEmpty();
        session.disconnect();
    }

    @Test
    void presenceCountsPeopleOnALesson() throws Exception {
        String trainer = signUp("FORMATEUR", "Sami");
        String nour = signUp("APPRENANT", "Nour");
        String rim = signUp("APPRENANT", "Rim");
        Number courseId = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Présence " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lessonId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", nour, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", rim, null);
        String topic = "/topic/lessons/" + lessonId + "/presence";

        BlockingQueue<Map<String, Object>> seenByNour = new LinkedBlockingQueue<>();
        StompSession first = connect(nour);
        first.subscribe(topic, collector(seenByNour));
        assertThat(seenByNour.poll(5, TimeUnit.SECONDS)).containsEntry("count", 1);

        // A second person arrives: everyone is told there are two
        StompSession second = connect(rim);
        second.subscribe(topic, collector(new LinkedBlockingQueue<>()));
        assertThat(seenByNour.poll(5, TimeUnit.SECONDS)).containsEntry("count", 2);

        // They leave: back to one
        second.disconnect();
        assertThat(seenByNour.poll(5, TimeUnit.SECONDS)).containsEntry("count", 1);
        first.disconnect();
    }

    private static StompFrameHandler collector(BlockingQueue<Map<String, Object>> into) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                into.add((Map<String, Object>) payload);
            }
        };
    }

    // ------------------------------------------------------------------ helpers

    private StompSession connect(String token) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new MappingJackson2MessageConverter());
        StompHeaders connect = new StompHeaders();
        connect.add("Authorization", "Bearer " + token);
        return client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), connect,
                new StompSessionHandlerAdapter() {}).get(5, TimeUnit.SECONDS);
    }

    private List<Object> inbox(String token, String query) {
        return http.exchange("/api/questions/inbox" + query, HttpMethod.GET, new HttpEntity<>(headers(token)),
                new ParameterizedTypeReference<List<Object>>() {}).getBody();
    }

    private List<Object> types(String token) {
        return list(call(HttpMethod.GET, "/api/me/notifications", token, null).getBody().get("items")).stream()
                .map(n -> map(n).get("type")).toList();
    }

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
