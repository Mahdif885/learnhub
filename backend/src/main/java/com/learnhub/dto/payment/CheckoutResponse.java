package com.learnhub.dto.payment;

/** @param redirectUrl where to send the browser: the Stripe payment page, or the simulated checkout page */
public record CheckoutResponse(Long purchaseId, String redirectUrl) {}
