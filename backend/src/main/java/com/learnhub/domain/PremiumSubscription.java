package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A learner's Premium subscription (one per learner, kept after it ends so that it can restart).
 * Premium is active while {@code active} is true and {@code currentPeriodEnd} is in the future.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "premium_subscriptions")
public class PremiumSubscription extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, length = 20)
    private String provider;

    /** Subscription id at the provider (sub_... for Stripe); null for the simulated provider. */
    private String providerSubscriptionId;

    @Column(nullable = false)
    private boolean active;

    /** Ends at the end of the paid period instead of renewing. */
    @Column(nullable = false)
    private boolean cancelAtPeriodEnd;

    private Instant currentPeriodEnd;

    @Column(nullable = false)
    private int monthlyCents;

    public boolean coversNow(Instant now) {
        return active && currentPeriodEnd != null && currentPeriodEnd.isAfter(now);
    }
}
