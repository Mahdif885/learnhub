package com.learnhub.repository;

import com.learnhub.domain.TutorMessage;
import com.learnhub.domain.TutorRole;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface TutorMessageRepository extends JpaRepository<TutorMessage, Long> {

    /** Latest messages of a conversation, newest first (reverse them for display). */
    @Query("select m from TutorMessage m where m.user.id = :userId and m.course.id = :courseId order by m.createdAt desc, m.id desc")
    List<TutorMessage> latest(@Param("userId") Long userId, @Param("courseId") Long courseId, Pageable page);

    long countByUserIdAndRoleAndCreatedAtAfter(Long userId, TutorRole role, Instant after);

    @Modifying
    @Query("delete from TutorMessage m where m.user.id = :userId and m.course.id = :courseId")
    int deleteConversation(@Param("userId") Long userId, @Param("courseId") Long courseId);

    @Modifying
    @Query("delete from TutorMessage m where m.course.id = :courseId")
    int deleteByCourseId(@Param("courseId") Long courseId);
}
