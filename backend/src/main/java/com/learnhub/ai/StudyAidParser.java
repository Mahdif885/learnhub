package com.learnhub.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.dto.study.StudyAidDto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the model's revision material and keeps what is usable.
 * Expected: {@code {"summary": "…", "keyPoints": ["…"], "flashcards": [{"question": "…", "answer": "…"}]}};
 * {@code points}, {@code cards}, {@code front}/{@code back} and {@code q}/{@code a} are accepted too.
 */
public final class StudyAidParser {

    public static final int MAX_POINTS = 7;
    public static final int MAX_CARDS = 10;

    public record Result(String summary, List<String> keyPoints, List<StudyAidDto.Flashcard> flashcards) {
        /** Usable: a summary and at least three flashcards. */
        public boolean usable() {
            return summary != null && !summary.isBlank() && flashcards.size() >= 3;
        }
    }

    private StudyAidParser() {
    }

    public static Result parse(String answer, ObjectMapper json) {
        JsonNode root = readJson(answer, json);
        if (root == null || !root.isObject()) {
            return new Result(null, List.of(), List.of());
        }
        String summary = clip(text(root, "summary", "resume", "résumé"), 1_500);

        List<String> points = new ArrayList<>();
        Set<String> seenPoints = new HashSet<>();
        JsonNode pointNodes = first(root, "keyPoints", "points", "key_points", "pointsCles");
        if (pointNodes != null && pointNodes.isArray()) {
            for (JsonNode p : pointNodes) {
                String point = clip(p.isTextual() ? p.asText() : text(p, "text", "point"), 300);
                if (point != null && !point.isBlank() && points.size() < MAX_POINTS && seenPoints.add(key(point))) {
                    points.add(point.replace('\n', ' '));
                }
            }
        }

        List<StudyAidDto.Flashcard> cards = new ArrayList<>();
        Set<String> seenCards = new HashSet<>();
        JsonNode cardNodes = first(root, "flashcards", "cards", "fiches");
        if (cardNodes != null && cardNodes.isArray()) {
            for (JsonNode c : cardNodes) {
                String question = clip(text(c, "question", "front", "q", "recto"), 300);
                String answerText = clip(text(c, "answer", "back", "a", "verso", "reponse", "réponse"), 600);
                if (question == null || question.isBlank() || answerText == null || answerText.isBlank()
                        || cards.size() >= MAX_CARDS || !seenCards.add(key(question))) {
                    continue;
                }
                cards.add(new StudyAidDto.Flashcard(question, answerText));
            }
        }
        return new Result(summary, points, cards);
    }

    private static JsonNode first(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.get(name);
            if (value != null && !value.isNull()) {
                return value;
            }
        }
        return null;
    }

    private static String text(JsonNode node, String... names) {
        JsonNode value = node == null ? null : first(node, names);
        return value == null || !value.isValueNode() ? null : value.asText().strip();
    }

    private static String clip(String value, int max) {
        if (value == null) {
            return null;
        }
        String v = value.strip();
        return v.length() <= max ? v : v.substring(0, max - 1).strip() + "…";
    }

    private static String key(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }

    private static JsonNode readJson(String answer, ObjectMapper json) {
        if (answer == null) {
            return null;
        }
        int start = answer.indexOf('{');
        int end = answer.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return json.readTree(answer.substring(start, end + 1));
        } catch (IOException e) {
            return null;
        }
    }
}
