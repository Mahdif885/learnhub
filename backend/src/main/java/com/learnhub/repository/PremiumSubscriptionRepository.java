package com.learnhub.repository;

import com.learnhub.domain.PremiumSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PremiumSubscriptionRepository extends JpaRepository<PremiumSubscription, Long> {

    Optional<PremiumSubscription> findByUserId(Long userId);

    Optional<PremiumSubscription> findByProviderSubscriptionId(String providerSubscriptionId);

    @Query("select count(s) from PremiumSubscription s where s.active = true and s.currentPeriodEnd > :now")
    long countActive(@Param("now") Instant now);
}
