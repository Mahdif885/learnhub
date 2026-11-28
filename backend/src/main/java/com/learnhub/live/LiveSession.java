package com.learnhub.live;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One live classroom quiz, kept in memory only: a snapshot of the quiz's questions, the people who joined with a
 * nickname, and their answers. Nothing is scored and nothing is saved. All methods are called under the session lock.
 */
final class LiveSession {

    enum State { LOBBY, QUESTION, REVEAL, ENDED }

    record Choice(long id, String text, boolean correct) {}

    record Question(String text, String type, String explanation, List<Choice> choices) {
        Set<Long> correctIds() {
            Set<Long> ids = new java.util.HashSet<>();
            choices.forEach(c -> {
                if (c.correct()) {
                    ids.add(c.id());
                }
            });
            return ids;
        }
    }

    final String code;
    final long hostId;
    final long quizId;
    final String quizTitle;
    final List<Question> questions;
    /** Secret participant id -> nickname, in joining order. */
    final Map<String, String> participants = new LinkedHashMap<>();
    /** One map per question: participant id -> chosen choice ids. */
    final List<Map<String, Set<Long>>> answers = new ArrayList<>();
    State state = State.LOBBY;
    int index = -1;
    /** Bumped on every change, so clients know when to refresh. */
    long version = 1;
    Instant touchedAt = Instant.now();

    LiveSession(String code, long hostId, long quizId, String quizTitle, List<Question> questions) {
        this.code = code;
        this.hostId = hostId;
        this.quizId = quizId;
        this.quizTitle = quizTitle;
        this.questions = questions;
        questions.forEach(q -> answers.add(new HashMap<>()));
    }

    Question current() {
        return index >= 0 && index < questions.size() ? questions.get(index) : null;
    }

    void changed() {
        version++;
        touchedAt = Instant.now();
    }

    /** How many picked each choice of question {@code i}. */
    Map<Long, Integer> counts(int i) {
        Map<Long, Integer> counts = new LinkedHashMap<>();
        questions.get(i).choices().forEach(c -> counts.put(c.id(), 0));
        answers.get(i).values().forEach(set -> set.forEach(id -> counts.merge(id, 1, Integer::sum)));
        return counts;
    }

    /** Answers to question {@code i} that are exactly right. */
    int correctCount(int i) {
        Set<Long> correct = questions.get(i).correctIds();
        return (int) answers.get(i).values().stream().filter(correct::equals).count();
    }
}
