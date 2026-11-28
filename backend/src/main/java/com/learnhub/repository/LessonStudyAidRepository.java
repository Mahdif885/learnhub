package com.learnhub.repository;

import com.learnhub.domain.LessonStudyAid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LessonStudyAidRepository extends JpaRepository<LessonStudyAid, Long> {

    Optional<LessonStudyAid> findByLessonId(Long lessonId);
}
