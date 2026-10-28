package com.learnhub.service;

import com.learnhub.domain.AttemptAnswer;
import com.learnhub.domain.Choice;
import com.learnhub.domain.Question;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.QuizAttempt;
import com.learnhub.dto.quiz.AttemptDto;
import com.learnhub.dto.quiz.AttemptResultDto;
import com.learnhub.dto.quiz.AttemptSummaryDto;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds the attempt DTOs. Call inside a transaction: walks lazy associations. */
@Component
public class QuizViews {

    public AttemptSummaryDto summary(QuizAttempt a) {
        return new AttemptSummaryDto(a.getId(), a.getAttemptNumber(), a.getStatus(), a.getStartedAt(), a.getSubmittedAt(),
                a.getScore(), a.getMaxScore(), a.getPercentage(), a.getPassed());
    }

    /** Questions in the order served to this learner (shuffled once at the start, then stable). */
    public List<Question> orderedQuestions(QuizAttempt attempt) {
        List<Question> questions = attempt.getQuiz().getQuestions();
        if (attempt.getQuestionOrder() == null || attempt.getQuestionOrder().isBlank()) {
            return questions;
        }
        List<Long> order = Arrays.stream(attempt.getQuestionOrder().split(",")).map(Long::valueOf).toList();
        Map<Long, Integer> rank = new HashMap<>();
        for (int i = 0; i < order.size(); i++) {
            rank.put(order.get(i), i);
        }
        return questions.stream()
                .sorted(Comparator.comparingInt(q -> rank.getOrDefault(q.getId(), Integer.MAX_VALUE)))
                .toList();
    }

    public static Instant deadline(QuizAttempt attempt) {
        Integer limit = attempt.getQuiz().getTimeLimitSeconds();
        return limit == null ? null : attempt.getStartedAt().plusSeconds(limit);
    }

    public AttemptDto inProgress(QuizAttempt attempt) {
        Quiz quiz = attempt.getQuiz();
        var questions = orderedQuestions(attempt).stream()
                .map(q -> new AttemptDto.Question(q.getId(), q.getText(), q.getType(), q.getPoints(), choices(q)))
                .toList();
        return new AttemptDto(attempt.getId(), quiz.getId(), quiz.getTitle(), attempt.getAttemptNumber(),
                attempt.getStartedAt(), deadline(attempt), Instant.now(), questions);
    }

    public AttemptResultDto result(QuizAttempt attempt) {
        Quiz quiz = attempt.getQuiz();
        boolean reveal = quiz.isShowCorrection();
        Map<Long, AttemptAnswer> answers = attempt.getAnswers().stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));

        var questions = orderedQuestions(attempt).stream().map(q -> {
            AttemptAnswer answer = answers.get(q.getId());
            List<Long> selected = answer == null ? List.of()
                    : answer.getSelectedChoices().stream().map(Choice::getId).sorted().toList();
            return new AttemptResultDto.QuestionResult(
                    q.getId(), q.getText(), q.getType(), q.getPoints(),
                    answer == null ? 0 : answer.getEarnedPoints(),
                    answer != null && answer.isCorrect(),
                    selected,
                    reveal ? QuizGrader.correctChoiceIds(q).stream().sorted().toList() : null,
                    reveal ? q.getExplanation() : null,
                    choices(q));
        }).toList();

        return new AttemptResultDto(summary(attempt), quiz.getId(), quiz.getTitle(),
                quiz.getModule().getCourse().getSlug(), quiz.getPassingScore(), reveal, questions);
    }

    private static List<AttemptDto.Choice> choices(Question q) {
        return q.getChoices().stream().map(c -> new AttemptDto.Choice(c.getId(), c.getText())).toList();
    }
}
