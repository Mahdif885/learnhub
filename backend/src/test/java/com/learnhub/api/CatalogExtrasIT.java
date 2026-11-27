package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import com.learnhub.mail.Email;
import com.learnhub.mail.MailService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/** Catalog sorting, trainer pages, announcements and review moderation (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class CatalogExtrasIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @MockitoBean
    MailService mail;

    @Test
    void sortsTheCatalogShowsTrainersAndAnnouncesToLearners() {
        String trainer = signUp("FORMATEUR", "Leila");
        String nour = signUp("APPRENANT", "Nour");
        String rim = signUp("APPRENANT", "Rim");
        String admin = login("admin-it@test.tn");

        // Three courses: A popular, B best rated, C newest and paid
        Map<String, Object> a = course(trainer, "Alpha", null);
        Map<String, Object> b = course(trainer, "Bravo", null);
        Map<String, Object> c = course(trainer, "Charlie", 1500);
        for (String learner : List.of(nour, rim)) {
            enrollAndStart(learner, a);
        }
        enrollAndStart(nour, b);
        review(nour, a, 3);
        review(rim, a, 4);
        review(nour, b, 5);

        assertThat(titles("")).containsExactly("Charlie", "Bravo", "Alpha");
        assertThat(titles("&sort=popular")).containsExactly("Alpha", "Bravo", "Charlie");
        assertThat(titles("&sort=rating")).containsExactly("Bravo", "Alpha", "Charlie");
        assertThat(titles("&sort=price")).containsExactly("Bravo", "Alpha", "Charlie");
        assertThat(titles("&price=paid")).containsExactly("Charlie");
        assertThat(titles("&price=free&sort=popular")).containsExactly("Alpha", "Bravo");
        assertThat(http.getForEntity("/api/courses?sort=cheapest", String.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Public trainer page, no account needed
        Number trainerId = (Number) map(map(a.get("summary")).get("trainer")).get("id");
        Map<String, Object> page = http.exchange("/api/public/trainers/" + trainerId, HttpMethod.GET, null, JSON).getBody();
        assertThat(page).containsEntry("firstName", "Leila").containsEntry("courseCount", 3).containsEntry("learners", 2)
                .containsEntry("ratingCount", 3).containsEntry("ratingAverage", 4.0);
        assertThat(list(page.get("courses"))).hasSize(3);
        Number learnerId = (Number) call(HttpMethod.GET, "/api/auth/me", nour, null).getBody().get("id");
        assertThat(http.getForEntity("/api/public/trainers/" + learnerId, String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // Announcement: only the trainer posts, enrolled learners read it and are notified, by e-mail too
        Number courseId = (Number) map(a.get("summary")).get("id");
        String path = "/api/courses/" + courseId + "/announcements";
        Map<String, Object> body = Map.of("title", "Session en direct jeudi", "body", "Rendez-vous à 18 h.", "email", true);
        assertThat(call(HttpMethod.POST, path, nour, body).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ResponseEntity<Map<String, Object>> posted = call(HttpMethod.POST, path, trainer, body);
        assertThat(posted.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(posted.getBody()).containsEntry("recipients", 2);

        Map<String, Object> seen = call(HttpMethod.GET, path, rim, null).getBody();
        assertThat(seen).containsEntry("canPost", false);
        assertThat(map(list(seen.get("items")).get(0))).containsEntry("title", "Session en direct jeudi").containsEntry("recipients", null);
        String outsider = signUp("APPRENANT", "Sami");
        assertThat(call(HttpMethod.GET, path, outsider, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        await().untilAsserted(() -> assertThat(types(rim)).contains("COURSE_ANNOUNCEMENT"));
        verify(mail, timeout(5000).atLeast(2)).send(argThat(e -> e.subject().contains("Session en direct jeudi")));

        // Moderation: admins list and remove reviews; the author is told
        assertThat(call(HttpMethod.GET, "/api/admin/reviews", trainer, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        Map<String, Object> reviews = call(HttpMethod.GET, "/api/admin/reviews?q=charlie", admin, null).getBody();
        assertThat(reviews).containsEntry("totalElements", 0);
        reviews = call(HttpMethod.GET, "/api/admin/reviews?q=bravo", admin, null).getBody();
        assertThat(reviews).containsEntry("totalElements", 1);
        Number reviewId = (Number) map(list(reviews.get("content")).get(0)).get("id");
        assertThat(call(HttpMethod.DELETE, "/api/admin/reviews/" + reviewId + "?reason=Hors%20sujet", admin, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET, "/api/admin/reviews", admin, null).getBody()).containsEntry("totalElements", 2);
        assertThat(types(nour)).contains("REVIEW_REMOVED");
    }

    // ------------------------------------------------------------------ helpers

    private List<Object> titles(String query) {
        Map<String, Object> page = http.exchange("/api/courses?size=50" + query, HttpMethod.GET, null, JSON).getBody();
        return list(page.get("content")).stream().map(c -> map(c).get("title")).toList();
    }

    private Map<String, Object> course(String trainer, String title, Integer priceCents) {
        var request = new java.util.HashMap<String, Object>(Map.of("title", title, "level", "BEGINNER"));
        if (priceCents != null) {
            request.put("priceCents", priceCents);
        }
        Map<String, Object> created = call(HttpMethod.POST, "/api/trainer/courses", trainer, request).getBody();
        Number id = (Number) map(created.get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + id + "/modules", trainer, Map.of("title", "M")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L", "type", "TEXT", "content", "x"));
        call(HttpMethod.POST, "/api/trainer/courses/" + id + "/publish", trainer, null);
        // Published one after the other: Charlie is the newest
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return call(HttpMethod.GET, "/api/trainer/courses/" + id, trainer, null).getBody();
    }

    private void enrollAndStart(String learner, Map<String, Object> course) {
        Number id = (Number) map(course.get("summary")).get("id");
        call(HttpMethod.POST, "/api/courses/" + id + "/enroll", learner, null);
        Number lesson = (Number) map(list(map(list(course.get("modules")).get(0)).get("lessons")).get(0)).get("id");
        call(HttpMethod.PUT, "/api/lessons/" + lesson + "/progress", learner, Map.of("completed", true));
    }

    private void review(String learner, Map<String, Object> course, int rating) {
        Number id = (Number) map(course.get("summary")).get("id");
        assertThat(call(HttpMethod.PUT, "/api/courses/" + id + "/reviews/mine", learner, Map.of("rating", rating)).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    private List<Object> types(String token) {
        return list(call(HttpMethod.GET, "/api/me/notifications", token, null).getBody().get("items")).stream()
                .map(n -> map(n).get("type")).toList();
    }

    /** An admin account, created through the database layer the same way the seeder does. */
    @Autowired
    com.learnhub.repository.UserRepository users;
    @Autowired
    org.springframework.security.crypto.password.PasswordEncoder encoder;

    private String login(String email) {
        if (!users.existsByEmailIgnoreCase(email)) {
            users.save(new com.learnhub.domain.User(email, encoder.encode("Admin123!"), "Ada", "Admin", com.learnhub.domain.Role.ADMIN));
        }
        return http.postForEntity("/api/auth/login", Map.of("email", email, "password", "Admin123!"), AuthResponse.class).getBody().token();
    }

    private String signUp(String role, String firstName) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", firstName, "lastName", "Amri", "role", role);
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
