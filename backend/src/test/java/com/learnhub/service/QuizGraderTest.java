package com.learnhub.service;

import com.learnhub.domain.Choice;
import com.learnhub.domain.Question;
import com.learnhub.domain.QuestionType;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class QuizGraderTest {

    /** Question with choices whose ids are 1, 2, 3... in order. */
    private static Question question(QuestionType type, double points, boolean... correct) {
        Question q = new Question("Q", type, points, null);
        for (int i = 0; i < correct.length; i++) {
            Choice c = new Choice("C" + (i + 1), correct[i]);
            ReflectionTestUtils.setField(c, "id", (long) (i + 1));
            q.addChoice(c);
        }
        return q;
    }

    @Test
    void singleChoiceNeedsTheRightAnswer() {
        Question q = question(QuestionType.SINGLE_CHOICE, 2, false, true, false);
        assertThat(QuizGrader.earnedPoints(q, Set.of(2L))).isEqualTo(2);
        assertThat(QuizGrader.earnedPoints(q, Set.of(1L))).isZero();
        assertThat(QuizGrader.earnedPoints(q, Set.of(1L, 2L))).isZero();
    }

    @Test
    void multipleChoiceIsAllOrNothing() {
        Question q = question(QuestionType.MULTIPLE_CHOICE, 3, true, true, false);
        assertThat(QuizGrader.isCorrect(q, Set.of(1L, 2L))).isTrue();
        assertThat(QuizGrader.isCorrect(q, Set.of(1L))).isFalse();
        assertThat(QuizGrader.isCorrect(q, Set.of(1L, 2L, 3L))).isFalse();
    }

    @Test
    void unansweredQuestionScoresZero() {
        Question q = question(QuestionType.TRUE_FALSE, 1, false, true);
        assertThat(QuizGrader.isCorrect(q, Set.of())).isFalse();
    }

    @Test
    void choicesFromAnotherQuestionAreIgnored() {
        Question q = question(QuestionType.SINGLE_CHOICE, 1, true, false);
        assertThat(QuizGrader.isCorrect(q, Set.of(1L, 999L))).isTrue();
        assertThat(QuizGrader.isCorrect(q, Set.of(999L))).isFalse();
    }

    @Test
    void percentageIsRoundedToOneDecimal() {
        assertThat(QuizGrader.percentage(2, 3)).isEqualTo(66.7);
        assertThat(QuizGrader.percentage(0, 0)).isZero();
        assertThat(QuizGrader.percentage(4, 4)).isEqualTo(100);
    }
}
