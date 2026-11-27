package com.learnhub.dto.payment;

import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.Purchase;
import com.learnhub.domain.PurchaseType;

import java.time.Instant;

public record PurchaseDto(Long id, PurchaseType type, Long courseId, String courseTitle, String courseSlug, int amountCents,
                          String currency, String provider, PaymentStatus status, Instant createdAt, Instant paidAt) {

    public static PurchaseDto from(Purchase p) {
        var course = p.getCourse();
        return new PurchaseDto(p.getId(), p.getType(), course == null ? null : course.getId(),
                course == null ? null : course.getTitle(), course == null ? null : course.getSlug(), p.getAmountCents(),
                p.getCurrency(), p.getProvider(), p.getStatus(), p.getCreatedAt(), p.getPaidAt());
    }
}
