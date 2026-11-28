package com.learnhub.repository;

import com.learnhub.domain.CodeExercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodeExerciseRepository extends JpaRepository<CodeExercise, Long> {

    Optional<CodeExercise> findByLessonId(Long lessonId);
}
