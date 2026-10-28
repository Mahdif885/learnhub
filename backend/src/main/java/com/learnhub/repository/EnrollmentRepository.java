package com.learnhub.repository;

import com.learnhub.domain.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    List<Enrollment> findByUserIdOrderByLastAccessedAtDesc(Long userId);

    List<Enrollment> findByCourseId(Long courseId);

    long countByCourseId(Long courseId);

    boolean existsByCourseId(Long courseId);
}
