package com.learnhub.repository;

import com.learnhub.domain.PendingRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {

    Optional<PendingRegistration> findByEmailIgnoreCase(String email);

    Optional<PendingRegistration> findByTokenHash(String tokenHash);

    /** Sign-ups never confirmed: their link has expired, nothing to keep. */
    @Modifying
    @Query("delete from PendingRegistration p where p.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
