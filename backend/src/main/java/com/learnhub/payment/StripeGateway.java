package com.learnhub.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The few Stripe API calls LearnHub needs, over plain HTTP (form-encoded requests, JSON responses):
 * Checkout Sessions for payments and subscriptions, and reading or updating a subscription.
 *
 * <p>The API version is pinned with the {@code Stripe-Version} header, so the response fields used here do not
 * change when Stripe releases a new version. Payments are never trusted from the browser: the backend reads the
 * session from Stripe before granting access.</p>
 */
@Component
public class StripeGateway {

    /** API version the parsing below was written for. */
    static final String API_VERSION = "2024-06-20";
    private static final Logger log = LoggerFactory.getLogger(StripeGateway.class);

    private final AppProperties.Payments config;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public StripeGateway(AppProperties properties, ObjectMapper json) {
        this.config = properties.payments();
        this.json = json;
    }

    /** What to sell in a Checkout Session. */
    public record CheckoutRequest(boolean subscription, String productName, int amountCents, String currency,
                                  String customerEmail, Long purchaseId, Long userId, String successUrl, String cancelUrl) {}

    public record Session(String id, String url) {}

    /**
     * @param complete       the customer finished the checkout
     * @param paid           the money is collected ({@code payment_status} paid)
     * @param subscriptionId the subscription created, in subscription mode
     */
    public record SessionState(String id, boolean complete, boolean paid, String subscriptionId, String clientReferenceId) {}

    /** @param active status active or trialing (past_due, unpaid and canceled end Premium) */
    public record SubscriptionState(String id, boolean active, boolean cancelAtPeriodEnd, Instant currentPeriodEnd) {}

    public Session createCheckout(CheckoutRequest r) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("mode", r.subscription() ? "subscription" : "payment");
        form.put("success_url", r.successUrl());
        form.put("cancel_url", r.cancelUrl());
        form.put("client_reference_id", String.valueOf(r.purchaseId()));
        form.put("customer_email", r.customerEmail());
        form.put("locale", "fr");
        form.put("metadata[purchaseId]", String.valueOf(r.purchaseId()));
        form.put("metadata[userId]", String.valueOf(r.userId()));
        form.put("line_items[0][quantity]", "1");
        form.put("line_items[0][price_data][currency]", r.currency());
        form.put("line_items[0][price_data][unit_amount]", String.valueOf(r.amountCents()));
        form.put("line_items[0][price_data][product_data][name]", r.productName());
        if (r.subscription()) {
            form.put("line_items[0][price_data][recurring][interval]", "month");
            form.put("subscription_data[metadata][userId]", String.valueOf(r.userId()));
        }
        JsonNode session = call("POST", "/v1/checkout/sessions", form);
        return new Session(session.path("id").asText(), session.path("url").asText());
    }

    public SessionState retrieveCheckout(String sessionId) {
        JsonNode s = call("GET", "/v1/checkout/sessions/" + encode(sessionId), Map.of());
        String subscription = s.path("subscription").isTextual() ? s.path("subscription").asText()
                : s.path("subscription").path("id").asText(null);
        return new SessionState(s.path("id").asText(), "complete".equals(s.path("status").asText()),
                "paid".equals(s.path("payment_status").asText()), subscription, s.path("client_reference_id").asText(null));
    }

    public SubscriptionState retrieveSubscription(String subscriptionId) {
        return subscription(call("GET", "/v1/subscriptions/" + encode(subscriptionId), Map.of()));
    }

    /** Stop (or resume) the automatic renewal: Premium stays until the end of the paid month. */
    public SubscriptionState setCancelAtPeriodEnd(String subscriptionId, boolean cancel) {
        return subscription(call("POST", "/v1/subscriptions/" + encode(subscriptionId),
                Map.of("cancel_at_period_end", String.valueOf(cancel))));
    }

    static SubscriptionState subscription(JsonNode s) {
        String status = s.path("status").asText();
        long end = s.path("current_period_end").asLong(0);
        return new SubscriptionState(s.path("id").asText(), status.equals("active") || status.equals("trialing"),
                s.path("cancel_at_period_end").asBoolean(false), end == 0 ? null : Instant.ofEpochSecond(end));
    }

    static String formEncode(Map<String, String> form) {
        return form.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private JsonNode call(String method, String path, Map<String, String> form) {
        if (config.stripeSecretKey() == null || config.stripeSecretKey().isBlank()) {
            throw new PaymentException("Le paiement Stripe n'est pas configuré (STRIPE_SECRET_KEY manquante)");
        }
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(config.stripeBaseUrl() + path))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + config.stripeSecretKey())
                .header("Stripe-Version", API_VERSION);
        if (method.equals("POST")) {
            request.header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(formEncode(form)));
        } else {
            request.GET();
        }
        try {
            HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode body = json.readTree(response.body());
            if (response.statusCode() >= 400) {
                String message = body.path("error").path("message").asText("erreur " + response.statusCode());
                log.warn("Stripe {} {} failed: {} {}", method, path, response.statusCode(), message);
                throw new PaymentException(response.statusCode() == 401
                        ? "Le paiement Stripe est mal configuré (clé refusée). Prévenez l'administrateur."
                        : "Le paiement n'a pas pu être préparé : " + message);
            }
            return body;
        } catch (IOException e) {
            log.warn("Stripe unreachable: {}", e.getMessage());
            throw new PaymentException("Le service de paiement est injoignable. Réessayez dans un instant.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PaymentException("La demande de paiement a été interrompue.");
        }
    }
}
