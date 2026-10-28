package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A single unit of learning: a video, a document or a rich-text page.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "lessons")
public class Lesson extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LessonType type;

    /** Rich text body for TEXT lessons, or optional notes for VIDEO/DOCUMENT lessons. */
    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private int position;

    /** Video length or estimated reading time, in seconds. */
    private Integer durationSeconds;

    /** Free preview lessons are visible without enrollment. */
    @Column(nullable = false)
    private boolean preview = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;

    /** Video or document file, for VIDEO and DOCUMENT lessons. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "media_id")
    private MediaFile media;

    public Lesson(String title, LessonType type, String content, Integer durationSeconds) {
        this.title = title;
        this.type = type;
        this.content = content;
        this.durationSeconds = durationSeconds;
    }
}
