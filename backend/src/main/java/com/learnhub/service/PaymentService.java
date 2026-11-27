package com.learnhub.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.config.AppProperties;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentAccess;
import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.Purchase;
import com.learnhub.domain.PurchaseType;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.payment.CheckoutRequest;
import com.learnhub.dto.payment.CheckoutResponse;
import com.learnhub.dto.payment.PaymentConfigDto;
import com.learnhub.dto.payment.PurchaseDto;
import com.learnhub.exception.ApiException;
import com.learnhub.payment.PaymentException;
import com.learnhub.payment.StripeGateway;
import com.learnhub.payment.StripeSignature;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Course sales and Premium.
 *
 * <ol>
 *   <li>{@link #checkout}: a PENDING purchase, then the payment page (Stripe Checkout, or the simulated page)</li>
 *   <li>Back from the payment page, {@link #confirm} asks Stripe whether the session is paid; the Stripe webhook does
 *       the same if the learner closes the tab. The simulated page calls {@link #paySimulated}.</li>
 *   <li>{@link #fulfill}, once only: PAID, then enrollment (course) or Premium activation, and notifications</li>
 * </ol>
 * Access is never granted on the browser's word: only a payment confirmed by the provider unlocks content.
 */
@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final AppProperties.Payments config;
    private final PurchaseRepository purchases;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseAccess access;
    private final PremiumService premium;
    private final StripeGateway stripe;
    private final RealtimeNotifier notifier;
    private final ObjectMapper json;

    public PaymentService(AppProperties properties, PurchaseRepository purchases, CourseRepository courses,
                          EnrollmentRepository enrollments, UserRepository users, CourseAccess access, PremiumService premium,
                          StripeGateway stripe, RealtimeNotifier notifier, ObjectMapper json) {
        this.config = properties.payments();
        this.purchases = purchases;
        this.courses = courses;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.premium = premium;
        this.stripe = stripe;
        this.notifier = notifier;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public PaymentConfigDto config() {
        return new PaymentConfigDto(config.provider(), config.currency(), config.premiumMonthlyCents());
    }

    public CheckoutResponse checkout(CheckoutRequest request, AppUserPrincipal user) {
        Purchase purchase = new Purchase();
        purchase.setUser(users.getReferenceById(user.id()));
        purchase.setType(request.type());
        purchase.setCurrency(config.currency());
        purchase.setProvider(config.provider());
        String productName;
        if (request.type() == PurchaseType.COURSE) {
            if (request.courseId() == null) {
                throw ApiException.badRequest("Choisissez un cours");
            }
            Course course = courses.findById(request.courseId())
                    .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                    .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
            if (!course.isPaid()) {
                throw ApiException.badRequest("Ce cours est gratuit : inscrivez-vous directement");
            }
            if (access.canEdit(course, user)) {
                throw ApiException.badRequest("Vous avez déjà accès à vos propres cours");
            }
            if (access.purchased(course, user)) {
                throw ApiException.conflict("Vous avez déjà acheté ce cours");
            }
            purchase.setCourse(course);
            purchase.setAmountCents(course.getPriceCents());
            productName = course.getTitle();
        } else {
            if (premium.isActive(user.id())) {
                throw ApiException.conflict("Votre abonnement Premium est déjà actif");
            }
            purchase.setAmountCents(config.premiumMonthlyCents());
            productName = "LearnHub Premium (mensuel)";
        }
        purchases.save(purchase);

        String redirect;
        if (config.stripe()) {
            try {
                StripeGateway.Session session = stripe.createCheckout(new StripeGateway.CheckoutRequest(
                        request.type() == PurchaseType.PREMIUM, productName, purchase.getAmountCents(), config.currency(),
                        user.email(), purchase.getId(), user.id(),
                        config.publicUrl() + "/payment/return?session_id={CHECKOUT_SESSION_ID}",
                        config.publicUrl() + "/payment/cancel?purchase=" + purchase.getId()));
                purchase.setProviderReference(session.id());
                redirect = session.url();
            } catch (PaymentException e) {
                throw new ApiException(Response.Status.BAD_GATEWAY, e.getMessage());
            }
        } else {
            purchase.setProviderReference("sim_" + purchase.getId());
            redirect = "/checkout/simulated/" + purchase.getId();
        }
        return new CheckoutResponse(purchase.getId(), redirect);
    }

    /** Back from the payment page. Idempotent: a purchase is only fulfilled once. */
    public PurchaseDto confirm(String sessionId, Long purchaseId, AppUserPrincipal user) {
        Purchase purchase = (sessionId != null && !sessionId.isBlank()
                ? purchases.findByProviderReference(sessionId)
                : purchaseId == null ? java.util.Optional.<Purchase>empty() : purchases.findById(purchaseId))
                .filter(p -> p.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Paiement introuvable"));
        if (purchase.getStatus() == PaymentStatus.PENDING && "stripe".equals(purchase.getProvider())) {
            checkWithStripe(purchase);
        }
        return PurchaseDto.from(purchase);
    }

    @Transactional(readOnly = true)
    public PurchaseDto pending(Long purchaseId, AppUserPrincipal user) {
        return PurchaseDto.from(own(purchaseId, user));
    }

    /** The simulated payment page: no money moves; only available when the simulated provider is on. */
    public PurchaseDto paySimulated(Long purchaseId, AppUserPrincipal user) {
        Purchase purchase = own(purchaseId, user);
        if (!"simulated".equals(purchase.getProvider()) || config.stripe()) {
            throw ApiException.forbidden("Le paiement simulé n'est pas activé");
        }
        if (purchase.getStatus() == PaymentStatus.PENDING) {
            fulfill(purchase, null);
        }
        return PurchaseDto.from(purchase);
    }

    /** The learner left the payment page. */
    public void cancel(Long purchaseId, AppUserPrincipal user) {
        Purchase purchase = own(purchaseId, user);
        if (purchase.getStatus() == PaymentStatus.PENDING) {
            purchase.setStatus(PaymentStatus.CANCELED);
        }
    }

    @Transactional(readOnly = true)
    public List<PurchaseDto> mine(AppUserPrincipal user) {
        return purchases.findByUserIdAndStatusOrderByPaidAtDesc(user.id(), PaymentStatus.PAID).stream().map(PurchaseDto::from).toList();
    }

    /**
     * Stripe webhook. The signature proves the event comes from Stripe; the objects are then read again from the
     * API rather than trusted from the event, which also keeps the parsing independent of the event's API version.
     */
    public void webhook(String payload, String signature) {
        if (!StripeSignature.isValid(payload, signature, config.stripeWebhookSecret(), Instant.now())) {
            throw ApiException.badRequest("Signature Stripe invalide");
        }
        JsonNode event;
        try {
            event = json.readTree(payload);
        } catch (IOException e) {
            throw ApiException.badRequest("Événement illisible");
        }
        String type = event.path("type").asText();
        JsonNode object = event.path("data").path("object");
        switch (type) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded" ->
                    purchases.findByProviderReference(object.path("id").asText())
                            .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                            .ifPresent(this::checkWithStripe);
            case "customer.subscription.updated", "customer.subscription.deleted" -> premium.syncFromStripe(object.path("id").asText());
            case "invoice.paid" -> {
                // Field moved between API versions: top level before 2025, under parent afterwards
                String subscription = object.path("subscription").asText(
                        object.path("parent").path("subscription_details").path("subscription").asText(""));
                if (!subscription.isBlank()) {
                    premium.syncFromStripe(subscription);
                }
            }
            default -> log.debug("Stripe event ignored: {}", type);
        }
    }

    // ------------------------------------------------------------------ internals

    private void checkWithStripe(Purchase purchase) {
        try {
            StripeGateway.SessionState session = stripe.retrieveCheckout(purchase.getProviderReference());
            if (session.complete() && session.paid()) {
                fulfill(purchase, session.subscriptionId());
            }
        } catch (PaymentException e) {
            throw new ApiException(Response.Status.BAD_GATEWAY, e.getMessage());
        }
    }

    private void fulfill(Purchase purchase, String providerSubscriptionId) {
        purchase.setStatus(PaymentStatus.PAID);
        purchase.setPaidAt(Instant.now());
        Long userId = purchase.getUser().getId();
        String learnerEmail = purchase.getUser().getEmail();
        if (purchase.getType() == PurchaseType.COURSE) {
            Course course = purchase.getCourse();
            Enrollment enrollment = enrollments.findByUserIdAndCourseId(userId, course.getId())
                    .orElseGet(() -> new Enrollment(users.getReferenceById(userId), course));
            enrollment.setAccess(EnrollmentAccess.PURCHASE);
            enrollments.save(enrollment);

            String trainerEmail = course.getTrainer().getEmail();
            var sale = NotificationMessage.of("COURSE_SOLD", "Nouvelle vente",
                    purchase.getUser().getFullName() + " a acheté « " + course.getTitle() + " »",
                    Map.of("courseId", course.getId(), "amountCents", purchase.getAmountCents()));
            var receipt = NotificationMessage.of("PURCHASE_CONFIRMED", "Achat confirmé",
                    "Vous avez accès à « " + course.getTitle() + " ». Bonne formation !",
                    Map.of("courseId", course.getId(), "courseSlug", course.getSlug()));
            AfterCommit.run(() -> {
                notifier.notifyUser(trainerEmail, sale);
                notifier.notifyUser(learnerEmail, receipt);
            });
        } else {
            premium.activate(purchase, providerSubscriptionId);
            var welcome = NotificationMessage.of("PREMIUM_STARTED", "Bienvenue dans Premium",
                    "Tous les cours payants sont maintenant ouverts pour vous.", Map.of());
            AfterCommit.run(() -> notifier.notifyUser(learnerEmail, welcome));
        }
        log.info("Payment {} confirmed: {} {} {}", purchase.getId(), purchase.getType(), purchase.getAmountCents(), purchase.getCurrency());
    }

    private Purchase own(Long purchaseId, AppUserPrincipal user) {
        return purchases.findById(purchaseId)
                .filter(p -> p.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Paiement introuvable"));
    }
}
