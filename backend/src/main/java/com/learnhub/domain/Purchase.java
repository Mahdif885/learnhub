package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A payment: one course, or the first month of Premium. Created PENDING when the checkout starts,
 * PAID only once the payment provider has confirmed it.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "purchases", indexes = {
        @Index(name = "idx_purchase_user", columnList = "user_id, status"),
        @Index(name = "idx_purchase_reference", columnList = "providerReference")})
public class Purchase extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** The course bought; null for Premium. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseType type;

    @Column(nullable = false)
    private int amountCents;

    @Column(nullable = false, length = 3)
    private String currency;

    /** "stripe" or "simulated" */
    @Column(nullable = false, length = 20)
    private String provider;

    /** Checkout session id at the provider (cs_... for Stripe). */
    @Column(length = 255)
    private String providerReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    private Instant paidAt;
}
