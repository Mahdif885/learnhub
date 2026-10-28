package com.learnhub.repository;

import com.learnhub.domain.AttemptStatus;
import com.learnhub.domain.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    long countByUserIdAndQuizId(Long userId, Long quizId);

    @Query("select count(a) > 0 from QuizAttempt a where a.quiz.module.id = :moduleId")
    boolean existsForModule(@Param("moduleId") Long moduleId);

    @Query("select count(a) > 0 from QuizAttempt a where a.quiz.module.course.id = :courseId")
    boolean existsForCourse(@Param("courseId") Long courseId);

    List<QuizAttempt> findByUserIdAndQuizIdOrderByAttemptNumberDesc(Long userId, Long quizId);

    Optional<QuizAttempt> findFirstByUserIdAndQuizIdAndStatus(Long userId, Long quizId, AttemptStatus status);

    List<QuizAttempt> findByQuizIdOrderByStartedAtDesc(Long quizId);

    boolean existsByQuizId(Long quizId);
}
