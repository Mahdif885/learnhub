package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One message of a learner's conversation with the AI tutor of a course.
 * There is one conversation per user and course; answers are saved once fully written.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tutor_messages", indexes = {
        @Index(name = "idx_tutor_conversation", columnList = "user_id, course_id, createdAt"),
        @Index(name = "idx_tutor_user_time", columnList = "user_id, role, createdAt")})
public class TutorMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    /** Lesson open when the question was asked (no foreign key: the lesson may be deleted later). */
    private Long lessonId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TutorRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Token usage of an answer, for cost follow-up. */
    private Integer inputTokens;

    private Integer outputTokens;
}
