package com.learnhub.dto.payment;

import com.learnhub.domain.PurchaseType;
import jakarta.validation.constraints.NotNull;

/** @param courseId required for a COURSE purchase */
public record CheckoutRequest(@NotNull PurchaseType type, Long courseId) {}
