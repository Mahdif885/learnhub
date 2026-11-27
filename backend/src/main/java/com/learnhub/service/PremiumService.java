package com.learnhub.service;

import com.learnhub.config.AppProperties;
import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.PremiumSubscription;
import com.learnhub.domain.Purchase;
import com.learnhub.domain.PurchaseType;
import com.learnhub.dto.payment.SubscriptionDto;
import com.learnhub.exception.ApiException;
import com.learnhub.payment.PaymentException;
import com.learnhub.payment.StripeGateway;
import com.learnhub.repository.PremiumSubscriptionRepository;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Premium subscriptions.
 *
 * <p>Whether Premium is active is answered from the database. When a paid month is over and the subscription
 * was not cancelled, the renewal is checked: with Stripe by reading the subscription (so the app stays right
 * even if no webhook reaches it), with the simulated provider by renewing it. Each renewal is recorded as a
 * Premium payment.</p>
 */
@Service
public class PremiumService {

    private static final Logger log = LoggerFactory.getLogger(PremiumService.class);

    private final PremiumSubscriptionRepository subscriptions;
    private final PurchaseRepository purchases;
    private final StripeGateway stripe;
    private final AppProperties.Payments config;
    private final TransactionTemplate newTransaction;

    public PremiumService(PremiumSubscriptionRepository subscriptions, PurchaseRepository purchases, StripeGateway stripe,
                          AppProperties properties, PlatformTransactionManager transactionManager) {
        this.subscriptions = subscriptions;
        this.purchases = purchases;
        this.stripe = stripe;
        this.config = properties.payments();
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Whether the user has Premium right now. May sync an expired period with the provider. */
    public boolean isActive(Long userId) {
        if (userId == null) {
            return false;
        }
        Optional<PremiumSubscription> found = subscriptions.findByUserId(userId);
        if (found.isEmpty()) {
            return false;
        }
        Instant now = Instant.now();
        PremiumSubscription s = found.get();
        if (s.coversNow(now)) {
            return true;
        }
        if (!s.isActive()) {
            return false;
        }
        // The paid period is over: renewed, or ended?
        Boolean renewed = newTransaction.execute(status -> refresh(s.getId(), now));
        return Boolean.TRUE.equals(renewed);
    }

    @Transactional(readOnly = true)
    public SubscriptionDto mine(AppUserPrincipal user) {
        boolean active = isActive(user.id());
        return subscriptions.findByUserId(user.id())
                .map(s -> new SubscriptionDto(active, s.isCancelAtPeriodEnd(), s.getCurrentPeriodEnd(), s.getMonthlyCents(),
                        config.currency(), s.getProvider()))
                .orElse(new SubscriptionDto(false, false, null, config.premiumMonthlyCents(), config.currency(), config.provider()));
    }

    /** Stop the renewal: Premium stays until the end of the paid month. */
    @Transactional
    public SubscriptionDto setRenewal(AppUserPrincipal user, boolean renew) {
        PremiumSubscription s = subscriptions.findByUserId(user.id())
                .filter(sub -> sub.coversNow(Instant.now()))
                .orElseThrow(() -> ApiException.badRequest("Vous n'avez pas d'abonnement Premium en cours"));
        if (s.getProviderSubscriptionId() != null && "stripe".equals(s.getProvider())) {
            try {
                StripeGateway.SubscriptionState state = stripe.setCancelAtPeriodEnd(s.getProviderSubscriptionId(), !renew);
                apply(s, state);
            } catch (PaymentException e) {
                throw new ApiException(Response.Status.BAD_GATEWAY, e.getMessage());
            }
        } else {
            s.setCancelAtPeriodEnd(!renew);
        }
        return mine(user);
    }

    /** Re-reads a Stripe subscription (webhook or expired period). Unknown subscriptions are ignored. */
    @Transactional
    public void syncFromStripe(String subscriptionId) {
        subscriptions.findByProviderSubscriptionId(subscriptionId).ifPresent(s -> {
            Instant before = s.getCurrentPeriodEnd();
            apply(s, stripe.retrieveSubscription(subscriptionId));
            recordRenewal(s, before);
        });
    }

    /** Starts or restarts Premium after the first payment. */
    @Transactional
    public void activate(Purchase payment, String providerSubscriptionId) {
        PremiumSubscription s = subscriptions.findByUserId(payment.getUser().getId()).orElseGet(() -> {
            PremiumSubscription created = new PremiumSubscription();
            created.setUser(payment.getUser());
            return created;
        });
        s.setProvider(payment.getProvider());
        s.setProviderSubscriptionId(providerSubscriptionId);
        s.setMonthlyCents(payment.getAmountCents());
        s.setActive(true);
        s.setCancelAtPeriodEnd(false);
        s.setCurrentPeriodEnd(oneMonthAfter(Instant.now()));
        if (providerSubscriptionId != null) {
            try {
                apply(s, stripe.retrieveSubscription(providerSubscriptionId));
            } catch (PaymentException e) {
                log.warn("Premium activated without reading the Stripe subscription: {}", e.getMessage());
            }
        }
        subscriptions.save(s);
    }

    private boolean refresh(Long subscriptionId, Instant now) {
        PremiumSubscription s = subscriptions.findById(subscriptionId).orElseThrow();
        Instant before = s.getCurrentPeriodEnd();
        if (s.isCancelAtPeriodEnd()) {
            s.setActive(false);
        } else if ("stripe".equals(s.getProvider()) && s.getProviderSubscriptionId() != null) {
            try {
                apply(s, stripe.retrieveSubscription(s.getProviderSubscriptionId()));
            } catch (PaymentException e) {
                // Stripe unreachable: keep access a little longer rather than locking out a paying learner
                log.warn("Premium renewal not checked: {}", e.getMessage());
                return before != null && before.isAfter(now.minusSeconds(3 * 24 * 3600));
            }
        } else {
            // Simulated provider: the subscription renews itself every month until cancelled
            Instant end = before == null ? now : before;
            while (!end.isAfter(now)) {
                end = oneMonthAfter(end);
            }
            s.setCurrentPeriodEnd(end);
        }
        recordRenewal(s, before);
        return s.coversNow(now);
    }

    private static void apply(PremiumSubscription s, StripeGateway.SubscriptionState state) {
        s.setActive(state.active());
        s.setCancelAtPeriodEnd(state.cancelAtPeriodEnd());
        if (state.currentPeriodEnd() != null) {
            s.setCurrentPeriodEnd(state.currentPeriodEnd());
        }
    }

    /** One Premium payment per month added to the subscription, for the revenue figures and "my purchases". */
    private void recordRenewal(PremiumSubscription s, Instant previousEnd) {
        if (previousEnd == null || s.getCurrentPeriodEnd() == null) {
            return;
        }
        Instant month = previousEnd;
        int guard = 0;
        // A day of tolerance: Stripe periods follow the billing anchor, not exactly our month arithmetic
        while (!oneMonthAfter(month).minusSeconds(24 * 3600).isAfter(s.getCurrentPeriodEnd()) && guard++ < 24) {
            Purchase renewal = new Purchase();
            renewal.setUser(s.getUser());
            renewal.setType(PurchaseType.PREMIUM);
            renewal.setAmountCents(s.getMonthlyCents());
            renewal.setCurrency(config.currency());
            renewal.setProvider(s.getProvider());
            renewal.setStatus(PaymentStatus.PAID);
            renewal.setPaidAt(month);
            purchases.save(renewal);
            month = oneMonthAfter(month);
        }
    }

    static Instant oneMonthAfter(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC).plusMonths(1).toInstant();
    }
}
