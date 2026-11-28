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

    List<QuizAttempt> findTop5ByUserIdAndStatusNotOrderBySubmittedAtDesc(Long userId, AttemptStatus status);

    /** Best graded percentage per quiz for a user, across all courses: rows of [quizId, bestPercentage]. */
    @Query("select a.quiz.id, max(a.percentage) from QuizAttempt a "
            + "where a.user.id = :userId and a.percentage is not null group by a.quiz.id")
    List<Object[]> bestPercentagesForUser(@Param("userId") Long userId);

    /** Graded attempts (submitted or expired) of every quiz of a course. */
    @Query("select a from QuizAttempt a where a.quiz.module.course.id = :courseId and a.percentage is not null")
    List<QuizAttempt> gradedForCourse(@Param("courseId") Long courseId);

    /** Quizzes of a course that the user has passed at least once. */
    @Query("select distinct a.quiz.id from QuizAttempt a "
            + "where a.user.id = :userId and a.quiz.module.course.id = :courseId and a.passed = true")
    List<Long> passedQuizIds(@Param("userId") Long userId, @Param("courseId") Long courseId);

    /** Best graded percentage per quiz of a course for a user: rows of [quizId, bestPercentage]. */
    @Query("select a.quiz.id, max(a.percentage) from QuizAttempt a "
            + "where a.user.id = :userId and a.quiz.module.course.id = :courseId and a.percentage is not null "
            + "group by a.quiz.id")
    List<Object[]> bestPercentages(@Param("userId") Long userId, @Param("courseId") Long courseId);

    /** Attempts still marked as running for a user in one course (deadlines are checked by the caller). */
    @Query("select a from QuizAttempt a where a.user.id = :userId and a.quiz.module.course.id = :courseId and a.status = :status")
    List<QuizAttempt> findByUserAndCourseAndStatus(@Param("userId") Long userId, @Param("courseId") Long courseId,
                                                   @Param("status") AttemptStatus status);

    /** Rows of [quizId, userId, passed, startedAt] for every attempt on a quiz of a course (funnel). */
    @Query("select a.quiz.id, a.user.id, a.passed, a.startedAt from QuizAttempt a where a.quiz.module.course.id = :courseId")
    List<Object[]> funnelRows(@Param("courseId") Long courseId);
}
