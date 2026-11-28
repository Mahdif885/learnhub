package com.learnhub.api;

import com.learnhub.domain.Role;
import com.learnhub.dto.AuthResponse;
import com.learnhub.repository.UserRepository;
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
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Notifications, dashboards and administration on a real PostgreSQL (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class DashboardFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Autowired
    UserRepository users;

    @BeforeEach
    void patchCapableClient() {
        // PATCH needs java.net.http.HttpClient: the legacy HttpURLConnection does not support it
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void notificationsAndDashboardsFollowLearning() {
        String trainer = signUp("FORMATEUR").token();
        AuthResponse learnerAccount = signUp("APPRENANT");
        String learner = learnerAccount.token();

        Map<String, Object> summary = map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Dashboards " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary"));
        Number courseId = (Number) summary.get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        Number lesson = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);

        // The enrollment notification is saved for the trainer, then marked read
        Map<String, Object> notifications = call(HttpMethod.GET, "/api/me/notifications", trainer, null).getBody();
        assertThat(notifications.get("unreadCount")).isEqualTo(1);
        assertThat(map(list(notifications.get("items")).get(0)).get("type")).isEqualTo("ENROLLMENT_CREATED");
        call(HttpMethod.POST, "/api/me/notifications/read-all", trainer, null);
        assertThat(call(HttpMethod.GET, "/api/me/notifications", trainer, null).getBody().get("unreadCount")).isEqualTo(0);

        // Learner dashboard before and after finishing the course
        Map<String, Object> before = call(HttpMethod.GET, "/api/me/dashboard", learner, null).getBody();
        assertThat(map(before.get("resume")).get("resumeLessonId")).isEqualTo(lesson.intValue());
        call(HttpMethod.PUT, "/api/lessons/" + lesson + "/progress", learner, Map.of("completed", true, "secondsSpent", 120));
        Map<String, Object> after = call(HttpMethod.GET, "/api/me/dashboard", learner, null).getBody();
        Map<String, Object> stats = map(after.get("stats"));
        assertThat(after.get("resume")).isNull();
        assertThat(stats.get("completedCourses")).isEqualTo(1);
        assertThat(stats.get("certificates")).isEqualTo(1);
        assertThat(stats.get("lessonsCompleted")).isEqualTo(1);
        assertThat(stats.get("timeSpentSeconds")).isEqualTo(120);

        // The learner was told about the certificate
        List<Object> learnerItems = list(call(HttpMethod.GET, "/api/me/notifications", learner, null).getBody().get("items"));
        assertThat(learnerItems.stream().map(i -> map(i).get("type"))).contains("COURSE_COMPLETED", "CERTIFICATE_ISSUED");

        // Trainer dashboard and learners tab
        Map<String, Object> dashboard = call(HttpMethod.GET, "/api/trainer/dashboard", trainer, null).getBody();
        assertThat(map(dashboard.get("totals")).get("completions")).isEqualTo(1);
        assertThat(map(list(dashboard.get("courses")).get(0)).get("completionRate")).isEqualTo(100.0);
        assertThat(list(dashboard.get("enrollmentsPerWeek"))).hasSize(8);

        ResponseEntity<List<Map<String, Object>>> learners = http.exchange("/api/trainer/courses/" + courseId + "/learners",
                HttpMethod.GET, new HttpEntity<>(headers(trainer)), new ParameterizedTypeReference<>() {});
        assertThat(learners.getBody()).hasSize(1);
        assertThat(learners.getBody().get(0).get("progressPercent")).isEqualTo(100.0);
        assertThat(learners.getBody().get(0).get("certificateCode")).isNotNull();

        // Drop-off statistics: the one lesson was reached and finished, nobody stalled
        Map<String, Object> funnel = call(HttpMethod.GET, "/api/trainer/courses/" + courseId + "/funnel", trainer, null).getBody();
        assertThat(funnel.get("enrolled")).isEqualTo(1);
        assertThat(funnel.get("finished")).isEqualTo(1);
        Map<String, Object> step = map(list(funnel.get("steps")).get(0));
        assertThat(step.get("kind")).isEqualTo("LESSON");
        assertThat(step.get("reached")).isEqualTo(1);
        assertThat(step.get("completed")).isEqualTo(1);
        assertThat(step.get("averageSeconds")).isEqualTo(120);
        assertThat(step.get("stoppedHere")).isEqualTo(0);

        // Another trainer cannot see these learners; a learner cannot see a trainer dashboard
        String otherTrainer = signUp("FORMATEUR").token();
        assertThat(call(HttpMethod.GET, "/api/trainer/courses/" + courseId + "/learners", otherTrainer, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/trainer/courses/" + courseId + "/funnel", otherTrainer, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/trainer/dashboard", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void administratorsManageAccountsAndCategories() {
        AuthResponse adminAccount = signUp("APPRENANT");
        var promoted = users.findById(adminAccount.user().id()).orElseThrow();
        promoted.setRole(Role.ADMIN);
        users.save(promoted);
        String admin = login(adminAccount.user().email());
        AuthResponse learnerAccount = signUp("APPRENANT");

        assertThat(call(HttpMethod.GET, "/api/admin/stats", admin, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/admin/stats", learnerAccount.token(), null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Search, then disable an account: it can no longer log in
        Map<String, Object> found = call(HttpMethod.GET, "/api/admin/users?q=" + learnerAccount.user().email(), admin, null).getBody();
        assertThat(found.get("totalElements")).isEqualTo(1);
        assertThat(call(HttpMethod.PATCH, "/api/admin/users/" + learnerAccount.user().id(), admin, Map.of("enabled", false))
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.postForEntity("/api/auth/login", Map.of("email", learnerAccount.user().email(), "password", "Secret123"),
                String.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // An admin cannot change their own account
        assertThat(call(HttpMethod.PATCH, "/api/admin/users/" + adminAccount.user().id(), admin, Map.of("role", "APPRENANT"))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Categories: create, refuse a duplicate, refuse deleting one in use, delete an unused one
        String name = "Cybersécurité " + UUID.randomUUID().toString().substring(0, 6);
        ResponseEntity<Map<String, Object>> created = call(HttpMethod.POST, "/api/admin/categories", admin, Map.of("name", name));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Number categoryId = (Number) created.getBody().get("id");
        assertThat(call(HttpMethod.POST, "/api/admin/categories", admin, Map.of("name", name.toUpperCase())).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        call(HttpMethod.POST, "/api/trainer/courses", admin,
                Map.of("title", "Sécurité web", "level", "BEGINNER", "categoryId", categoryId));
        assertThat(call(HttpMethod.DELETE, "/api/admin/categories/" + categoryId, admin, null).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        Number unused = (Number) call(HttpMethod.POST, "/api/admin/categories", admin, Map.of("name", "Vide " + UUID.randomUUID()))
                .getBody().get("id");
        assertThat(call(HttpMethod.DELETE, "/api/admin/categories/" + unused, admin, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
    }

    // ------------------------------------------------------------------ helpers

    private AuthResponse signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Test", "lastName", role, "role", role);
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody();
    }

    private String login(String email) {
        return http.postForEntity("/api/auth/login", Map.of("email", email, "password", "Secret123"), AuthResponse.class)
                .getBody().token();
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
