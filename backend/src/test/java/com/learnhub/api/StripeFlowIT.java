package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import com.learnhub.payment.StripeSignature;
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
import org.springframework.http.MediaType;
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
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Stripe provider against a fake Stripe API (no account, no network): Checkout Session creation, confirmation
 * on return, and the signed webhook.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StripeFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    static final String WEBHOOK_SECRET = "whsec_test";
    /** "METHOD path headers | body" of each request received by the fake Stripe. */
    static final List<String> requests = new CopyOnWriteArrayList<>();
    static final AtomicInteger sessions = new AtomicInteger();
    static final HttpServer fakeStripe = startFakeStripe();

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @DynamicPropertySource
    static void stripeProperties(DynamicPropertyRegistry registry) {
        registry.add("app.seed.enabled", () -> "false");
        registry.add("app.minio.endpoint", () -> "http://localhost:1");
        registry.add("app.payments.provider", () -> "stripe");
        registry.add("app.payments.stripe-secret-key", () -> "sk_test_fake");
        registry.add("app.payments.stripe-webhook-secret", () -> WEBHOOK_SECRET);
        registry.add("app.payments.stripe-base-url", () -> "http://localhost:" + fakeStripe.getAddress().getPort());
        registry.add("app.payments.public-url", () -> "http://localhost:3000");
    }

    @AfterAll
    static void stop() {
        fakeStripe.stop(0);
    }

    @Autowired
    TestRestTemplate http;

    @Test
    void checkoutConfirmationAndWebhook() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        Map<String, Object> summary = map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Stripe " + UUID.randomUUID(), "level", "BEGINNER", "priceCents", 1900)).getBody().get("summary"));
        Number courseId = (Number) summary.get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/modules", trainer,
                Map.of("title", "M1")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L1", "type", "TEXT", "content", "T"));
        call(HttpMethod.POST, "/api/trainer/courses/" + courseId + "/publish", trainer, null);

        // Checkout: the browser goes to the URL returned by Stripe
        Map<String, Object> checkout = call(HttpMethod.POST, "/api/payments/checkout", learner,
                Map.of("type", "COURSE", "courseId", courseId)).getBody();
        assertThat(checkout.get("redirectUrl")).isEqualTo("https://checkout.stripe.test/cs_test_1");
        String created = requests.stream().filter(r -> r.startsWith("POST /v1/checkout/sessions")).findFirst().orElseThrow();
        assertThat(created).contains("Bearer sk_test_fake", "Stripe-Version=2024-06-20", "mode=payment",
                "line_items%5B0%5D%5Bprice_data%5D%5Bunit_amount%5D=1900", "line_items%5B0%5D%5Bprice_data%5D%5Bcurrency%5D=eur",
                "session_id%3D%7BCHECKOUT_SESSION_ID%7D");

        // Back on the site: the backend asks Stripe, which says paid
        Map<String, Object> confirmed = call(HttpMethod.POST, "/api/payments/confirm", learner, Map.of("sessionId", "cs_test_1")).getBody();
        assertThat(confirmed.get("status")).isEqualTo("PAID");
        assertThat(requests).anyMatch(r -> r.startsWith("GET /v1/checkout/sessions/cs_test_1"));
        Map<String, Object> page = http.exchange("/api/courses/" + summary.get("slug"), HttpMethod.GET,
                new HttpEntity<>(headers(learner)), JSON).getBody();
        assertThat(map(page.get("offer"))).containsEntry("purchased", true).containsEntry("canLearn", true);
        assertThat(page.get("enrolled")).isEqualTo(true);

        // The simulated payment is closed when Stripe is on
        assertThat(call(HttpMethod.POST, "/api/payments/purchases/" + confirmed.get("id") + "/pay", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // Premium paid, but the learner closed the tab: the signed webhook completes it
        Number premiumId = (Number) call(HttpMethod.POST, "/api/payments/checkout", learner, Map.of("type", "PREMIUM")).getBody().get("purchaseId");
        String event = "{\"id\":\"evt_1\",\"type\":\"checkout.session.completed\",\"data\":{\"object\":{\"id\":\"cs_test_2\"}}}";
        long now = Instant.now().getEpochSecond();
        HttpHeaders signed = new HttpHeaders();
        signed.setContentType(MediaType.APPLICATION_JSON);
        signed.set("Stripe-Signature", "t=" + now + ",v1=" + StripeSignature.sign(now + "." + event, WEBHOOK_SECRET));
        assertThat(http.exchange("/api/payments/webhook", HttpMethod.POST, new HttpEntity<>(event, signed), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/payments/purchases/" + premiumId, learner, null).getBody().get("status")).isEqualTo("PAID");
        assertThat(call(HttpMethod.GET, "/api/payments/subscription", learner, null).getBody())
                .containsEntry("active", true).containsEntry("provider", "stripe");

        // A forged event is refused
        signed.set("Stripe-Signature", "t=" + now + ",v1=" + StripeSignature.sign(now + "." + event, "whsec_wrong"));
        assertThat(http.exchange("/api/payments/webhook", HttpMethod.POST, new HttpEntity<>(event, signed), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // ------------------------------------------------------------------ fake Stripe API

    private static HttpServer startFakeStripe() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/v1/", exchange -> {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String path = exchange.getRequestURI().getPath();
                requests.add(exchange.getRequestMethod() + " " + path + " " + exchange.getRequestHeaders().getFirst("Authorization")
                        + " Stripe-Version=" + exchange.getRequestHeaders().getFirst("Stripe-Version") + " | " + body);
                String response;
                if (exchange.getRequestMethod().equals("POST") && path.equals("/v1/checkout/sessions")) {
                    int n = sessions.incrementAndGet();
                    response = "{\"id\":\"cs_test_" + n + "\",\"url\":\"https://checkout.stripe.test/cs_test_" + n + "\"}";
                } else if (path.startsWith("/v1/checkout/sessions/")) {
                    String id = path.substring(path.lastIndexOf('/') + 1);
                    boolean subscription = id.equals("cs_test_2");
                    response = "{\"id\":\"" + id + "\",\"status\":\"complete\",\"payment_status\":\"paid\",\"subscription\":"
                            + (subscription ? "\"sub_test_1\"" : "null") + "}";
                } else if (path.startsWith("/v1/subscriptions/")) {
                    response = "{\"id\":\"sub_test_1\",\"status\":\"active\",\"cancel_at_period_end\":false,\"current_period_end\":"
                            + (Instant.now().getEpochSecond() + 30 * 24 * 3600) + "}";
                } else {
                    response = "{\"error\":{\"message\":\"unknown\"}}";
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(404, response.length());
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(response.getBytes(StandardCharsets.UTF_8));
                    }
                    return;
                }
                byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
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
}
