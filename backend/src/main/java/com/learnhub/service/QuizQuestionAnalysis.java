package com.learnhub.service;

import com.learnhub.domain.QuestionType;
import com.learnhub.dto.quiz.QuizResultsDto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Item analysis of a quiz, question by question, from its graded attempts: how often each answer was chosen,
 * whether the question separates learners who did well from the others, and what deserves the trainer's attention.
 *
 * <ul>
 *   <li>Discrimination index: share of correct answers in the best half of the attempts (by score at the whole
 *       quiz) minus the same share in the other half, from -1 to 1. With an odd number the middle attempt is
 *       left out. Only computed from {@link #MIN_ATTEMPTS} attempts: below, it means nothing.</li>
 *   <li>Alerts, from {@link #MIN_ATTEMPTS} attempts too: {@code TOO_EASY} (95 % of correct answers or more),
 *       {@code TOO_HARD} (30 % or less), {@code STRONG_DISTRACTOR} (a wrong answer chosen by 40 % of the learners
 *       or more, and at least as often as the right one), {@code NOT_DISCRIMINATING} (index under 0.1 for a
 *       question that is neither too easy nor too hard).</li>
 * </ul>
 *
 * Plain values in, DTOs out: no entity, so it is tested without a database.
 */
public final class QuizQuestionAnalysis {

    public static final int MIN_ATTEMPTS = 6;
    static final double TOO_EASY_FROM = 95;
    static final double TOO_HARD_UNTIL = 30;
    static final double STRONG_DISTRACTOR_FROM = 40;
    static final double DISCRIMINATING_FROM = 0.1;

    public record ChoiceInfo(Long id, String text, boolean correct) {}

    public record QuestionInfo(Long id, String text, QuestionType type, List<ChoiceInfo> choices) {}

    /** What one attempt answered to one question. */
    public record Answer(boolean correct, Set<Long> choiceIds) {}

    /** @param answers by question id; a question left out counts as wrong, with no answer chosen */
    public record Attempt(double percentage, Map<Long, Answer> answers) {}

    private QuizQuestionAnalysis() {
    }

    public static List<QuizResultsDto.QuestionStat> analyse(List<QuestionInfo> questions, List<Attempt> attempts) {
        int n = attempts.size();
        boolean enough = n >= MIN_ATTEMPTS;
        // Best scores first; ties keep their order (the sort is stable)
        List<Attempt> ranked = attempts.stream().sorted(Comparator.comparingDouble(Attempt::percentage).reversed()).toList();
        int half = n / 2;
        List<Attempt> best = ranked.subList(0, half);
        List<Attempt> others = ranked.subList(n - half, n);

        List<QuizResultsDto.QuestionStat> out = new ArrayList<>(questions.size());
        for (QuestionInfo q : questions) {
            int answered = 0;
            int correct = 0;
            for (Attempt a : attempts) {
                Answer answer = a.answers().get(q.id());
                if (answer != null) {
                    answered++;
                    if (answer.correct()) {
                        correct++;
                    }
                }
            }
            Double successRate = answered == 0 ? null : round1(100.0 * correct / answered);

            List<QuizResultsDto.ChoiceStat> choices = new ArrayList<>(q.choices().size());
            double topWrongShare = 0;
            double topRightShare = 0;
            for (ChoiceInfo c : q.choices()) {
                int picked = 0;
                for (Attempt a : attempts) {
                    Answer answer = a.answers().get(q.id());
                    if (answer != null && answer.choiceIds().contains(c.id())) {
                        picked++;
                    }
                }
                double share = answered == 0 ? 0 : round1(100.0 * picked / answered);
                choices.add(new QuizResultsDto.ChoiceStat(c.id(), c.text(), c.correct(), picked, share));
                if (c.correct()) {
                    topRightShare = Math.max(topRightShare, share);
                } else {
                    topWrongShare = Math.max(topWrongShare, share);
                }
            }

            Double discrimination = enough ? round2(correctShare(best, q.id()) - correctShare(others, q.id())) : null;
            List<String> alerts = new ArrayList<>();
            if (enough && successRate != null) {
                boolean tooEasy = successRate >= TOO_EASY_FROM;
                boolean tooHard = successRate <= TOO_HARD_UNTIL;
                if (tooEasy) {
                    alerts.add("TOO_EASY");
                }
                if (tooHard) {
                    alerts.add("TOO_HARD");
                }
                if (topWrongShare >= STRONG_DISTRACTOR_FROM && topWrongShare >= topRightShare) {
                    alerts.add("STRONG_DISTRACTOR");
                }
                if (!tooEasy && !tooHard && discrimination < DISCRIMINATING_FROM) {
                    alerts.add("NOT_DISCRIMINATING");
                }
            }
            out.add(new QuizResultsDto.QuestionStat(q.id(), q.text(), successRate, q.type(), answered, choices, discrimination, alerts));
        }
        return out;
    }

    /** Share (0 to 1) of the attempts of a group that answered the question correctly. */
    private static double correctShare(List<Attempt> group, Long questionId) {
        if (group.isEmpty()) {
            return 0;
        }
        long correct = group.stream().filter(a -> {
            Answer answer = a.answers().get(questionId);
            return answer != null && answer.correct();
        }).count();
        return (double) correct / group.size();
    }

    private static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static double round2(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
