package com.learnhub.repository;

import com.learnhub.domain.LessonAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface LessonAnswerRepository extends JpaRepository<LessonAnswer, Long> {

    @Query("select a from LessonAnswer a join fetch a.author where a.question.id in :questionIds order by a.createdAt asc")
    List<LessonAnswer> forQuestions(@Param("questionIds") Collection<Long> questionIds);

    long countByAuthorIdAndCreatedAtAfter(Long authorId, Instant since);
}
