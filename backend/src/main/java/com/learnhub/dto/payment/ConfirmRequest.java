package com.learnhub.dto.payment;

/** Back from the payment page: the Stripe session id, or the purchase id for the simulated provider. */
public record ConfirmRequest(String sessionId, Long purchaseId) {}
