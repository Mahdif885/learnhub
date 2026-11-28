package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * AI revision material of a lesson: a summary, key points and flashcards, generated once and shared by every learner.
 * {@code contentHash} is the fingerprint of the lesson text it was made from, to tell when the lesson has changed.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "lesson_study_aids")
public class LessonStudyAid extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Lesson lesson;

    @Column(nullable = false, length = 3_000)
    private String summary;

    /** Key points, one per line. */
    @Column(nullable = false, length = 4_000)
    private String keyPoints;

    /** Flashcards as JSON: [{"question", "answer"}]. */
    @Column(nullable = false, length = 12_000)
    private String flashcards;

    @Column(nullable = false, length = 64)
    private String contentHash;

    @Column(length = 100)
    private String model;
}
