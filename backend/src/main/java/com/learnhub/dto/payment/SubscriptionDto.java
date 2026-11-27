package com.learnhub.dto.payment;

import java.time.Instant;

/**
 * @param active            Premium right now
 * @param cancelAtPeriodEnd ends at {@code currentPeriodEnd} instead of renewing
 */
public record SubscriptionDto(boolean active, boolean cancelAtPeriodEnd, Instant currentPeriodEnd, int monthlyCents,
                              String currency, String provider) {}
