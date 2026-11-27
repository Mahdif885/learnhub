package com.learnhub.payment;

/** A payment problem whose message can be shown to the user. */
public class PaymentException extends RuntimeException {
    public PaymentException(String message) {
        super(message);
    }
}
