package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/** A learner's latest code for a lesson's exercise, and whether it has passed the tests once. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "code_submissions",
        uniqueConstraints = @UniqueConstraint(name = "uk_submission_user_lesson", columnNames = {"user_id", "lesson_id"}))
public class CodeSubmission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Lesson lesson;

    @Column(nullable = false, length = 20_000)
    private String code;

    @Column(nullable = false)
    private boolean passed = false;

    private Instant passedAt;
}
