package com.learnhub.repository;

import com.learnhub.domain.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findByCode(String code);

    Optional<Certificate> findByEnrollmentId(Long enrollmentId);

    boolean existsByCode(String code);

    List<Certificate> findByEnrollmentUserIdOrderByIssuedAtDesc(Long userId);
}
