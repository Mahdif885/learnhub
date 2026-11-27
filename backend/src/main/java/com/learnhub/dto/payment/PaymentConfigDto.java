package com.learnhub.dto.payment;

/** @param provider "stripe" or "simulated" */
public record PaymentConfigDto(String provider, String currency, int premiumMonthlyCents) {}
