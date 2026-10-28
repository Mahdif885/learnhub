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
 * An automatically graded evaluation attached to a module.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "quizzes")
public class Quiz extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String description;

    /** Null means no time limit. */
    private Integer timeLimitSeconds;

    /** Null means unlimited attempts. */
    private Integer maxAttempts;

    /** Minimum percentage (0-100) required to pass. */
    @Column(nullable = false)
    private int passingScore = 70;

    @Column(nullable = false)
    private boolean shuffleQuestions = false;

    /** Whether learners see the correct answers right after submitting. */
    @Column(nullable = false)
    private boolean showCorrection = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Question> questions = new ArrayList<>();

    public Quiz(String title, String description, int passingScore) {
        this.title = title;
        this.description = description;
        this.passingScore = passingScore;
    }

    public void addQuestion(Question question) {
        question.setQuiz(this);
        question.setPosition(questions.size());
        questions.add(question);
    }
}
