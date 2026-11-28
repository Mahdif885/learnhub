package com.learnhub.invoice;

import java.time.Instant;

/**
 * What an invoice shows. {@code description} is the line bought ("Cours : ...", "Abonnement Premium, 1 mois");
 * {@code provider} is "stripe" or "simulated".
 */
public record InvoiceData(String number, Instant paidAt, String buyerName, String buyerEmail, String description,
                          int amountCents, String currency, String provider, String providerReference) {}
