package com.learnhub.repository;

import com.learnhub.domain.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    long countByEnrollmentIdAndCompletedTrue(Long enrollmentId);

    @Query("select coalesce(sum(lp.timeSpentSeconds), 0) from LessonProgress lp where lp.enrollment.user.id = :userId")
    long totalTimeSpentByUser(@Param("userId") Long userId);

    @Query("select count(lp) from LessonProgress lp where lp.enrollment.user.id = :userId and lp.completed = true")
    long countCompletedByUser(@Param("userId") Long userId);

    @Query("select coalesce(sum(lp.timeSpentSeconds), 0) from LessonProgress lp where lp.enrollment.id = :enrollmentId")
    long totalTimeSpentByEnrollment(@Param("enrollmentId") Long enrollmentId);

    @Query("select lp.lesson.id from LessonProgress lp where lp.enrollment.id = :enrollmentId and lp.completed = true")
    List<Long> completedLessonIds(@Param("enrollmentId") Long enrollmentId);

    /** Removes progress rows before their lessons are deleted (foreign key). */
    @Modifying
    @Query("delete from LessonProgress lp where lp.lesson.id in :lessonIds")
    void deleteByLessonIds(@Param("lessonIds") Collection<Long> lessonIds);

    /** Rows of [lessonId, enrollmentId, completed, timeSpentSeconds, updatedAt] for every lesson of a course (funnel). */
    @Query("select lp.lesson.id, lp.enrollment.id, lp.completed, lp.timeSpentSeconds, lp.updatedAt from LessonProgress lp "
            + "where lp.lesson.module.course.id = :courseId")
    List<Object[]> funnelRows(@Param("courseId") Long courseId);
}
