package com.learnhub.api;

import com.learnhub.domain.Role;
import com.learnhub.dto.AuthResponse;
import com.learnhub.repository.PremiumSubscriptionRepository;
import com.learnhub.repository.UserRepository;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Paid courses and Premium with the simulated provider, on a real PostgreSQL (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1",
        "app.payments.provider=simulated", "app.payments.premium-monthly-cents=990"})
class PaymentFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Autowired
    UserRepository users;

    @Autowired
    PremiumSubscriptionRepository subscriptions;

    @Test
    void buyingACourseAndPremiumUnlockTheRightCourses() {
        String trainer = signUp("FORMATEUR").token();
        AuthResponse learnerAccount = signUp("APPRENANT");
        String learner = learnerAccount.token();

        // A price under the card minimum is refused
        assertThat(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Trop bas", "level", "BEGINNER", "priceCents", 30)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        Course sold = course(trainer, "Vendu", 1900);
        Course viaPremium = course(trainer, "Premium", 2900);
        Course free = course(trainer, "Gratuit", 0);

        // Paid course: visible, not open, enrollment refused until paid
        Map<String, Object> offer = map(http.exchange("/api/courses/" + sold.slug, HttpMethod.GET, new HttpEntity<>(headers(learner)), JSON)
                .getBody().get("offer"));
        assertThat(offer).containsEntry("paid", true).containsEntry("priceCents", 1900).containsEntry("canLearn", false);
        assertThat(call(HttpMethod.POST, "/api/courses/" + sold.id + "/enroll", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + sold.lessonId, learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, "/api/payments/checkout", learner, Map.of("type", "COURSE", "courseId", free.id))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Buy it through the simulated checkout
        Map<String, Object> checkout = call(HttpMethod.POST, "/api/payments/checkout", learner,
                Map.of("type", "COURSE", "courseId", sold.id)).getBody();
        Number purchaseId = (Number) checkout.get("purchaseId");
        assertThat(checkout.get("redirectUrl")).isEqualTo("/checkout/simulated/" + purchaseId);
        assertThat(call(HttpMethod.GET, "/api/payments/purchases/" + purchaseId, learner, null).getBody().get("status")).isEqualTo("PENDING");
        // Somebody else cannot pay or see it
        String intruder = signUp("APPRENANT").token();
        assertThat(call(HttpMethod.POST, "/api/payments/purchases/" + purchaseId + "/pay", intruder, null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(invoice(purchaseId, learner).getStatusCode()).isEqualTo(HttpStatus.CONFLICT); // not paid yet
        assertThat(call(HttpMethod.POST, "/api/payments/purchases/" + purchaseId + "/pay", learner, null).getBody().get("status"))
                .isEqualTo("PAID");
        // The PDF invoice, for the buyer only
        ResponseEntity<byte[]> invoice = invoice(purchaseId, learner);
        assertThat(invoice.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(invoice.getHeaders().getContentType().toString()).isEqualTo("application/pdf");
        assertThat(invoice.getHeaders().getContentDisposition().getFilename()).startsWith("facture-LH-");
        assertThat(new String(invoice.getBody(), 0, 5)).isEqualTo("%PDF-");
        assertThat(invoice(purchaseId, intruder).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + sold.lessonId, learner, null).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST, "/api/payments/checkout", learner, Map.of("type", "COURSE", "courseId", sold.id))
                .getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Premium opens the other paid course
        Number premiumId = (Number) call(HttpMethod.POST, "/api/payments/checkout", learner, Map.of("type", "PREMIUM"))
                .getBody().get("purchaseId");
        call(HttpMethod.POST, "/api/payments/purchases/" + premiumId + "/pay", learner, null);
        Map<String, Object> subscription = call(HttpMethod.GET, "/api/payments/subscription", learner, null).getBody();
        assertThat(subscription).containsEntry("active", true).containsEntry("monthlyCents", 990);
        assertThat(call(HttpMethod.POST, "/api/courses/" + viaPremium.id + "/enroll", learner, null).getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(call(HttpMethod.GET, "/api/lessons/" + viaPremium.lessonId, learner, null).getStatusCode()).isEqualTo(HttpStatus.OK);

        // Stopping the renewal keeps Premium until the end of the month
        assertThat(call(HttpMethod.POST, "/api/payments/subscription/cancel", learner, null).getBody())
                .containsEntry("active", true).containsEntry("cancelAtPeriodEnd", true);

        // My purchases, and the revenue for the trainer and the admin
        assertThat(http.exchange("/api/payments/mine", HttpMethod.GET, new HttpEntity<>(headers(learner)), LIST).getBody()).hasSize(2);
        Map<String, Object> totals = map(call(HttpMethod.GET, "/api/trainer/dashboard", trainer, null).getBody().get("totals"));
        assertThat(totals).containsEntry("sales", 1).containsEntry("revenueCents", 1900);
        AuthResponse adminAccount = signUp("APPRENANT");
        var admin = users.findById(adminAccount.user().id()).orElseThrow();
        admin.setRole(Role.ADMIN);
        users.save(admin);
        String adminToken = login(adminAccount.user().email());
        Map<String, Object> stats = call(HttpMethod.GET, "/api/admin/stats", adminToken, null).getBody();
        assertThat(stats).containsEntry("revenueCents", 2890).containsEntry("premiumSubscribers", 1);

        // Once Premium is over, the course followed through Premium closes; the bought one stays open
        var sub = subscriptions.findByUserId(learnerAccount.user().id()).orElseThrow();
        sub.setCurrentPeriodEnd(Instant.now().minusSeconds(60));
        subscriptions.save(sub);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + viaPremium.lessonId, learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + sold.lessonId, learner, null).getStatusCode()).isEqualTo(HttpStatus.OK);

        // The webhook only accepts events signed by Stripe
        HttpHeaders unsigned = new HttpHeaders();
        unsigned.set("Stripe-Signature", "t=1,v1=00");
        assertThat(http.exchange("/api/payments/webhook", HttpMethod.POST, new HttpEntity<>("{}", unsigned), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(http.getForEntity("/api/payments/config", Map.class).getBody()).containsEntry("provider", "simulated");
    }

    // ------------------------------------------------------------------ helpers

    private record Course(Number id, String slug, Number lessonId) {}

    private Course course(String trainer, String title, int priceCents) {
        Map<String, Object> created = call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", title + " " + UUID.randomUUID(), "level", "BEGINNER", "priceCents", priceCents)).getBody();
        Map<String, Object> summary = map(created.get("summary"));
        Number id = (Number) summary.get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + id + "/modules", trainer, Map.of("title", "M1"))
                .getBody().get("id");
        Number lessonId = (Number) call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer,
                Map.of("title", "L1", "type", "TEXT", "content", "Texte")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/courses/" + id + "/publish", trainer, null);
        return new Course(id, (String) summary.get("slug"), lessonId);
    }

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

    private ResponseEntity<byte[]> invoice(Number purchaseId, String token) {
        return http.exchange("/api/payments/purchases/" + purchaseId + "/invoice", HttpMethod.GET,
                new HttpEntity<>(headers(token)), byte[].class);
    }
}
