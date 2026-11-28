package com.learnhub.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.QuestionType;
import com.learnhub.dto.quiz.ChoiceRequest;
import com.learnhub.dto.quiz.QuestionRequest;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns a model's answer into quiz questions the editor accepts, and drops what does not hold up: a small local
 * model sometimes forgets the correct answer, marks two answers in a single-choice question or repeats itself.
 *
 * <p>Expected shape: {@code {"questions": [{"text", "type", "choices": [{"text", "correct"}], "explanation"}]}}.
 * Common variations are accepted: {@code question} for {@code text}, {@code answers} for {@code choices},
 * {@code isCorrect} for {@code correct}, French type names, text around the JSON.</p>
 */
public final class QuizDraftParser {

    /** What came out: usable questions, and how many were dropped. */
    public record Result(List<QuestionRequest> questions, int rejected) {}

    private QuizDraftParser() {
    }

    /**
     * @param avoid texts of questions that already exist, never proposed again
     * @param types allowed types; empty for all
     */
    public static Result parse(String answer, ObjectMapper json, Collection<String> avoid, Set<QuestionType> types, int max) {
        JsonNode root = readJson(answer, json);
        JsonNode items = root == null ? null : root.isArray() ? root : root.path("questions");
        if (items == null || !items.isArray()) {
            return new Result(List.of(), 0);
        }
        Set<String> seen = new HashSet<>();
        avoid.forEach(text -> seen.add(key(text)));
        List<QuestionRequest> out = new ArrayList<>();
        int rejected = 0;
        for (JsonNode item : items) {
            QuestionRequest question = question(item);
            if (question == null || (!types.isEmpty() && !types.contains(question.type())) || !seen.add(key(question.text()))
                    || out.size() >= max) {
                rejected++;
                continue;
            }
            out.add(question);
        }
        return new Result(out, rejected);
    }

    private static JsonNode readJson(String answer, ObjectMapper json) {
        if (answer == null) {
            return null;
        }
        // Tolerate a ```json fence or a sentence around the object
        int start = indexOfFirst(answer, '{', '[');
        int end = Math.max(answer.lastIndexOf('}'), answer.lastIndexOf(']'));
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return json.readTree(answer.substring(start, end + 1));
        } catch (IOException e) {
            return null;
        }
    }

    private static int indexOfFirst(String s, char a, char b) {
        int i = s.indexOf(a);
        int j = s.indexOf(b);
        return i < 0 ? j : j < 0 ? i : Math.min(i, j);
    }

    static QuestionRequest question(JsonNode item) {
        String text = clean(first(item, "text", "question", "enonce", "énoncé"), 2000);
        if (text == null) {
            return null;
        }
        List<ChoiceRequest> choices = new ArrayList<>();
        Set<String> choiceTexts = new HashSet<>();
        JsonNode list = item.has("choices") ? item.get("choices") : item.has("answers") ? item.get("answers") : item.path("options");
        for (JsonNode c : list) {
            String choice = clean(c.isTextual() ? c.asText() : first(c, "text", "label", "answer"), 1000);
            boolean correct = c.path("correct").asBoolean(c.path("isCorrect").asBoolean(c.path("is_correct").asBoolean(false)));
            if (choice != null && choiceTexts.add(key(choice))) {
                choices.add(new ChoiceRequest(null, choice, correct));
            }
        }
        QuestionType type = type(item.path("type").asText(""), choices);
        long correct = choices.stream().filter(ChoiceRequest::correct).count();
        String explanation = clean(first(item, "explanation", "explication"), 2000);
        switch (type) {
            case TRUE_FALSE -> {
                // Always "Vrai" then "Faux", whatever the model wrote
                Boolean answer = trueFalseAnswer(item, choices);
                if (answer == null) {
                    return null;
                }
                choices = List.of(new ChoiceRequest(null, "Vrai", answer), new ChoiceRequest(null, "Faux", !answer));
            }
            case SINGLE_CHOICE -> {
                if (choices.size() < 2 || choices.size() > 6 || correct != 1) {
                    return null;
                }
            }
            case MULTIPLE_CHOICE -> {
                if (choices.size() < 3 || choices.size() > 6 || correct < 1 || correct == choices.size()) {
                    return null;
                }
            }
        }
        return new QuestionRequest(null, text, type, type == QuestionType.MULTIPLE_CHOICE ? 2 : 1, explanation, choices);
    }

    private static QuestionType type(String raw, List<ChoiceRequest> choices) {
        String t = raw.toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (t.contains("TRUE") || t.contains("VRAI")) {
            return QuestionType.TRUE_FALSE;
        }
        if (t.contains("MULTIPLE") || t.contains("MULTI")) {
            return QuestionType.MULTIPLE_CHOICE;
        }
        if (t.isEmpty() && choices.size() == 2 && choices.stream().allMatch(c -> isTrueFalseWord(c.text()))) {
            return QuestionType.TRUE_FALSE;
        }
        if (t.isEmpty() && choices.stream().filter(ChoiceRequest::correct).count() > 1) {
            return QuestionType.MULTIPLE_CHOICE;
        }
        return QuestionType.SINGLE_CHOICE;
    }

    private static Boolean trueFalseAnswer(JsonNode item, List<ChoiceRequest> choices) {
        if (item.has("answer") && item.get("answer").isBoolean()) {
            return item.get("answer").asBoolean();
        }
        List<ChoiceRequest> marked = choices.stream().filter(ChoiceRequest::correct).toList();
        if (marked.size() != 1 || !isTrueFalseWord(marked.get(0).text())) {
            return null;
        }
        String word = key(marked.get(0).text());
        return word.equals("vrai") || word.equals("true");
    }

    private static boolean isTrueFalseWord(String text) {
        String k = key(text);
        return k.equals("vrai") || k.equals("faux") || k.equals("true") || k.equals("false");
    }

    private static String first(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.get(name);
            if (value != null && value.isTextual() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private static String clean(String value, int max) {
        if (value == null) {
            return null;
        }
        String s = value.strip().replaceAll("\\s+", " ");
        if (s.isEmpty()) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    /** Comparison key: lower case, no accents, no punctuation. */
    static String key(String text) {
        String s = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }
}
