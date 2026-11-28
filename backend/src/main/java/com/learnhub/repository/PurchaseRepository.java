package com.learnhub.repository;

import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    boolean existsByUserIdAndCourseIdAndStatus(Long userId, Long courseId, PaymentStatus status);

    Optional<Purchase> findByProviderReference(String providerReference);

    List<Purchase> findByUserIdAndStatusOrderByPaidAtDesc(Long userId, PaymentStatus status);

    @Query("select coalesce(sum(p.amountCents), 0) from Purchase p where p.status = com.learnhub.domain.PaymentStatus.PAID")
    long totalRevenue();

    /** [count, sum of amounts] of the paid sales of these courses. */
    @Query("select count(p), coalesce(sum(p.amountCents), 0) from Purchase p "
            + "where p.status = com.learnhub.domain.PaymentStatus.PAID and p.course.id in :courseIds")
    List<Object[]> salesOfCourses(@Param("courseIds") java.util.Collection<Long> courseIds);
}
