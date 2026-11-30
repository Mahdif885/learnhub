package com.learnhub.service;

import com.learnhub.domain.QuestionType;
import com.learnhub.dto.quiz.QuizResultsDto;
import com.learnhub.service.QuizQuestionAnalysis.Answer;
import com.learnhub.service.QuizQuestionAnalysis.Attempt;
import com.learnhub.service.QuizQuestionAnalysis.ChoiceInfo;
import com.learnhub.service.QuizQuestionAnalysis.QuestionInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class QuizQuestionAnalysisTest {

    /** One single-choice question: choice 1 is right, 2 and 3 are wrong. */
    private static final QuestionInfo QUESTION = new QuestionInfo(10L, "Capitale de la Tunisie ?", QuestionType.SINGLE_CHOICE,
            List.of(new ChoiceInfo(1L, "Tunis", true), new ChoiceInfo(2L, "Sfax", false), new ChoiceInfo(3L, "Sousse", false)));

    private static Attempt attempt(double percentage, long choice) {
        return new Attempt(percentage, Map.of(10L, new Answer(choice == 1, Set.of(choice))));
    }

    private static QuizResultsDto.QuestionStat analyse(Attempt... attempts) {
        return QuizQuestionAnalysis.analyse(List.of(QUESTION), List.of(attempts)).getFirst();
    }

    @Test
    void countsTheAnswersChosen() {
        var stat = analyse(attempt(100, 1), attempt(50, 2), attempt(40, 2), attempt(0, 3));

        assertThat(stat.answers()).isEqualTo(4);
        assertThat(stat.successRate()).isEqualTo(25.0);
        assertThat(stat.choices()).extracting(QuizResultsDto.ChoiceStat::picked).containsExactly(1, 2, 1);
        assertThat(stat.choices()).extracting(QuizResultsDto.ChoiceStat::share).containsExactly(25.0, 50.0, 25.0);
        // Under 6 attempts: no index, no alert
        assertThat(stat.discrimination()).isNull();
        assertThat(stat.alerts()).isEmpty();
    }

    @Test
    void aQuestionOnlyTheBestGetRightDiscriminates() {
        var stat = analyse(attempt(100, 1), attempt(90, 1), attempt(80, 1), attempt(40, 2), attempt(30, 3), attempt(20, 2));

        assertThat(stat.discrimination()).isEqualTo(1.0);
        assertThat(stat.successRate()).isEqualTo(50.0);
        assertThat(stat.alerts()).isEmpty();
    }

    @Test
    void flagsAQuestionThatDoesNotSeparateLearners() {
        // Right and wrong answers are spread evenly between the best and the other attempts
        var stat = analyse(attempt(100, 1), attempt(90, 2), attempt(80, 3), attempt(40, 1), attempt(30, 2), attempt(20, 3),
                attempt(10, 1));

        // 7 attempts: the middle one (40 %) is left out, 1 right out of 3 on each side
        assertThat(stat.discrimination()).isEqualTo(0.0);
        assertThat(stat.alerts()).containsExactly("NOT_DISCRIMINATING");
    }

    @Test
    void flagsTooEasyTooHardAndAStrongDistractor() {
        List<Attempt> allRight = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            allRight.add(attempt(100 - i, 1));
        }
        assertThat(QuizQuestionAnalysis.analyse(List.of(QUESTION), allRight).getFirst().alerts()).containsExactly("TOO_EASY");

        // 1 right out of 6, and "Sfax" attracts 4 of them
        var hard = analyse(attempt(100, 1), attempt(90, 2), attempt(80, 2), attempt(40, 2), attempt(30, 2), attempt(20, 3));
        assertThat(hard.successRate()).isEqualTo(16.7);
        assertThat(hard.alerts()).containsExactly("TOO_HARD", "STRONG_DISTRACTOR");
    }

    @Test
    void aQuestionLeftOutCountsAsWrongForTheIndexButNotAsAnAnswer() {
        Attempt blank = new Attempt(0, Map.of());
        var stat = analyse(attempt(100, 1), attempt(90, 1), attempt(80, 1), blank, blank, blank);

        assertThat(stat.answers()).isEqualTo(3);
        assertThat(stat.successRate()).isEqualTo(100.0);
        assertThat(stat.discrimination()).isEqualTo(1.0);
    }

    @Test
    void worksWithoutAnyAttempt() {
        var stat = QuizQuestionAnalysis.analyse(List.of(QUESTION), List.of()).getFirst();

        assertThat(stat.successRate()).isNull();
        assertThat(stat.answers()).isZero();
        assertThat(stat.choices()).extracting(QuizResultsDto.ChoiceStat::picked).containsExactly(0, 0, 0);
    }
}
