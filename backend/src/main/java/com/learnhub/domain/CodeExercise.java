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
 * A JavaScript exercise attached to a lesson: instructions, code to start from, and tests
 * ({@code test("…", () => expect(…).toBe(…))}) that run in the learner's browser.
 * The solution is shown to a learner only once their own code passes.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "code_exercises")
public class CodeExercise extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Lesson lesson;

    @Column(nullable = false, length = 4_000)
    private String instructions;

    @Column(nullable = false, length = 20_000)
    private String starterCode;

    @Column(nullable = false, length = 20_000)
    private String tests;

    @Column(length = 20_000)
    private String solution;
}
