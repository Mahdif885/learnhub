package com.learnhub.repository;

import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);

    @org.springframework.data.jpa.repository.Query(
            "select count(distinct e.user.id) from Enrollment e where e.course.trainer.id = :trainerId")
    long countLearnersOfTrainer(@org.springframework.data.repository.query.Param("trainerId") Long trainerId);

    List<Enrollment> findByUserIdOrderByLastAccessedAtDesc(Long userId);

    List<Enrollment> findByCourseId(Long courseId);

    long countByCourseId(Long courseId);

    List<Enrollment> findByUserIdAndStatus(Long userId, EnrollmentStatus status);

    long countByStatus(EnrollmentStatus status);

    List<Enrollment> findByCreatedAtAfter(Instant since);

    boolean existsByCourseId(Long courseId);
}
