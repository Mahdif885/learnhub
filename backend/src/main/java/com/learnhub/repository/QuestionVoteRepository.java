package com.learnhub.repository;

import com.learnhub.domain.QuestionVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionVoteRepository extends JpaRepository<QuestionVote, Long> {

    Optional<QuestionVote> findByQuestionIdAndUserId(Long questionId, Long userId);

    long countByQuestionId(Long questionId);

    /** [questionId, votes] pairs. */
    @Query("select v.question.id, count(v) from QuestionVote v where v.question.id in :ids group by v.question.id")
    List<Object[]> counts(@Param("ids") Collection<Long> questionIds);

    @Query("select v.question.id from QuestionVote v where v.user.id = :userId and v.question.id in :ids")
    List<Long> votedBy(@Param("userId") Long userId, @Param("ids") Collection<Long> questionIds);
}
