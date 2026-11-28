package com.learnhub.service;

import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.Purchase;
import com.learnhub.domain.PurchaseType;
import com.learnhub.exception.ApiException;
import com.learnhub.invoice.InvoiceData;
import com.learnhub.invoice.InvoicePdfGenerator;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

/** The PDF invoice of a paid purchase, for its buyer only. */
@Service
@Transactional(readOnly = true)
public class InvoiceService {

    public record Pdf(String fileName, byte[] bytes) {}

    private final PurchaseRepository purchases;
    private final InvoicePdfGenerator generator;

    public InvoiceService(PurchaseRepository purchases, InvoicePdfGenerator generator) {
        this.purchases = purchases;
        this.generator = generator;
    }

    public Pdf invoice(Long purchaseId, AppUserPrincipal user) {
        Purchase purchase = purchases.findById(purchaseId)
                .filter(p -> p.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Paiement introuvable"));
        if (purchase.getStatus() != PaymentStatus.PAID || purchase.getPaidAt() == null) {
            throw ApiException.conflict("La facture est disponible une fois le paiement confirmé");
        }
        String number = number(purchase);
        String description = purchase.getType() == PurchaseType.PREMIUM || purchase.getCourse() == null
                ? "Abonnement LearnHub Premium, 1 mois : accès à tous les cours payants"
                : "Cours en ligne : " + purchase.getCourse().getTitle();
        byte[] bytes = generator.generate(new InvoiceData(number, purchase.getPaidAt(), purchase.getUser().getFullName(),
                purchase.getUser().getEmail(), description, purchase.getAmountCents(), purchase.getCurrency(),
                purchase.getProvider(), purchase.getProviderReference()));
        return new Pdf("facture-" + number + ".pdf", bytes);
    }

    /** LH-2026-000042: year of payment, then the purchase id. Unique and stable. */
    static String number(Purchase purchase) {
        int year = purchase.getPaidAt().atZone(ZoneId.of("Africa/Tunis")).getYear();
        return "LH-%d-%06d".formatted(year, purchase.getId());
    }
}
