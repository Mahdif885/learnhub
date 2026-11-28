package com.learnhub.repository;

import com.learnhub.domain.LessonQuestion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface LessonQuestionRepository extends JpaRepository<LessonQuestion, Long> {

    @Query("select q from LessonQuestion q join fetch q.author where q.lesson.id = :lessonId order by q.createdAt desc")
    List<LessonQuestion> forLesson(@Param("lessonId") Long lessonId);

    /** The trainer's inbox: questions of their courses, newest first. */
    @Query("select q from LessonQuestion q join fetch q.author join fetch q.lesson join fetch q.course c "
            + "where c.trainer.id = :trainerId order by q.createdAt desc")
    List<LessonQuestion> inbox(@Param("trainerId") Long trainerId, Pageable page);

    /** Every question, newest first (administrators). */
    @Query("select q from LessonQuestion q join fetch q.author join fetch q.lesson join fetch q.course order by q.createdAt desc")
    List<LessonQuestion> inboxAll(Pageable page);

    long countByAuthorIdAndCreatedAtAfter(Long authorId, Instant since);

    long countByCourseId(Long courseId);
}
