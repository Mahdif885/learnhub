package com.learnhub.service;

import com.learnhub.domain.Choice;
import com.learnhub.domain.Question;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Instant scoring rules, kept free of persistence so they are easy to unit test.
 *
 * <p>A question is correct when the selected choices are exactly the correct choices
 * (all-or-nothing, also for multiple choice: one missing or one extra answer means 0 point).
 * Selected ids that do not belong to the question are ignored.</p>
 */
public final class QuizGrader {

    private QuizGrader() {
    }

    public static Set<Long> correctChoiceIds(Question question) {
        return question.getChoices().stream().filter(Choice::isCorrect).map(Choice::getId).collect(Collectors.toSet());
    }

    public static boolean isCorrect(Question question, Set<Long> selected) {
        Set<Long> valid = question.getChoices().stream().map(Choice::getId).collect(Collectors.toSet());
        Set<Long> answered = selected.stream().filter(valid::contains).collect(Collectors.toSet());
        return !answered.isEmpty() && answered.equals(correctChoiceIds(question));
    }

    public static double earnedPoints(Question question, Set<Long> selected) {
        return isCorrect(question, selected) ? question.getPoints() : 0;
    }

    /** Percentage rounded to one decimal, 0 when the quiz has no points. */
    public static double percentage(double score, double maxScore) {
        return maxScore <= 0 ? 0 : Math.round(score / maxScore * 1000) / 10.0;
    }
}
