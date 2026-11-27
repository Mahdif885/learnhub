package com.learnhub.repository;

import com.learnhub.domain.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    /** Number of lessons in a course, used to compute the progress percentage. */
    @Query("select count(l) from Lesson l where l.module.course.id = :courseId")
    long countByCourseId(@Param("courseId") Long courseId);

    /** Lessons that use a media file, to decide who may stream it. */
    List<Lesson> findByMediaId(Long mediaId);
}
