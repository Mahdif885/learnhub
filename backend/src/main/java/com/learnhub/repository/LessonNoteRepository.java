package com.learnhub.repository;

import com.learnhub.domain.LessonNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LessonNoteRepository extends JpaRepository<LessonNote, Long> {

    Optional<LessonNote> findByUserIdAndLessonId(Long userId, Long lessonId);

    /** The user's notes in one course, in programme order. */
    @Query("select n from LessonNote n join fetch n.lesson l join fetch l.module m where n.user.id = :userId "
            + "and m.course.id = :courseId order by m.position, l.position")
    List<LessonNote> forCourse(@Param("userId") Long userId, @Param("courseId") Long courseId);
}
