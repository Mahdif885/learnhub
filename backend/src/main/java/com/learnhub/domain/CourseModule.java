package com.learnhub.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * A chapter of a course. Holds ordered lessons and optional quizzes.
 * Named CourseModule to avoid clashing with java.lang.Module.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "course_modules")
public class CourseModule extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    /** Zero-based order inside the course (drag and drop updates it). */
    @Column(nullable = false)
    private int position;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @OneToMany(mappedBy = "module", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Lesson> lessons = new ArrayList<>();

    @OneToMany(mappedBy = "module", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Quiz> quizzes = new ArrayList<>();

    public CourseModule(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public void addLesson(Lesson lesson) {
        lesson.setModule(this);
        lesson.setPosition(lessons.size());
        lessons.add(lesson);
    }

    public void addQuiz(Quiz quiz) {
        quiz.setModule(this);
        quizzes.add(quiz);
    }
}
