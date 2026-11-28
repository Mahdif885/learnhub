package com.learnhub.repository;

import com.learnhub.domain.CodeSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodeSubmissionRepository extends JpaRepository<CodeSubmission, Long> {

    Optional<CodeSubmission> findByUserIdAndLessonId(Long userId, Long lessonId);
}
