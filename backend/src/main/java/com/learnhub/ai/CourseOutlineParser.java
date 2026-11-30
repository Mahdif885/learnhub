package com.learnhub.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.CourseLevel;
import com.learnhub.dto.course.CourseOutlineDto;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns a model's answer into the plan of a course and drops what cannot be used: modules without a lesson,
 * repeated titles, texts that are too long. A small local model does not always follow the requested shape.
 *
 * <p>Expected: {@code {"title", "shortDescription", "description", "objectives": ["…"], "skills": ["…"],
 * "modules": [{"title", "description", "lessons": [{"title", "summary"}]}]}}. French names are accepted too
 * ({@code titre}, {@code objectifs}, {@code competences}, {@code chapitres}, {@code lecons}, {@code resume}),
 * as well as lessons given as plain strings and text around the JSON.</p>
 */
public final class CourseOutlineParser {

    public static final int MAX_MODULES = 8;
    public static final int MAX_LESSONS = 8;
    public static final int MAX_OBJECTIVES = 6;
    public static final int MAX_SKILLS = 8;

    /**
     * @param outline  the plan, null when the answer is not usable
     * @param rejected modules and lessons dropped
     */
    public record Result(CourseOutlineDto outline, int rejected) {
        /** Usable: a title and at least one module with a lesson. */
        public boolean usable() {
            return outline != null;
        }
    }

    private CourseOutlineParser() {
    }

    /**
     * @param fallbackTitle used when the model gives no title (the trainer's topic)
     * @param level         level asked by the trainer, kept as is
     * @param model         name of the model, copied in the plan
     */
    public static Result parse(String answer, ObjectMapper json, String fallbackTitle, CourseLevel level, String model) {
        JsonNode root = readJson(answer, json);
        if (root == null || !root.isObject()) {
            return new Result(null, 0);
        }
        if (root.has("course") && root.get("course").isObject()) {
            root = root.get("course"); // {"course": {...}}
        } else if (root.has("cours") && root.get("cours").isObject()) {
            root = root.get("cours");
        }
        int rejected = 0;
        List<CourseOutlineDto.Module> modules = new ArrayList<>();
        Set<String> moduleTitles = new HashSet<>();
        JsonNode moduleNodes = first(root, "modules", "chapitres", "chapters", "sections");
        if (moduleNodes != null && moduleNodes.isArray()) {
            for (JsonNode m : moduleNodes) {
                String title = line(text(m, "title", "titre", "name", "nom"), 200);
                List<CourseOutlineDto.Lesson> lessons = new ArrayList<>();
                Set<String> lessonTitles = new HashSet<>();
                JsonNode lessonNodes = first(m, "lessons", "lecons", "leçons", "items");
                if (lessonNodes != null && lessonNodes.isArray()) {
                    for (JsonNode l : lessonNodes) {
                        String lessonTitle = line(l.isTextual() ? l.asText() : text(l, "title", "titre", "name", "nom"), 200);
                        if (lessonTitle == null || lessons.size() >= MAX_LESSONS || !lessonTitles.add(key(lessonTitle))) {
                            rejected++;
                            continue;
                        }
                        String summary = l.isTextual() ? null : clean(text(l, "summary", "resume", "résumé", "description", "content"), 1000);
                        lessons.add(new CourseOutlineDto.Lesson(lessonTitle, summary));
                    }
                }
                if (title == null || lessons.isEmpty() || modules.size() >= MAX_MODULES || !moduleTitles.add(key(title))) {
                    rejected++;
                    continue;
                }
                modules.add(new CourseOutlineDto.Module(title, clean(text(m, "description", "resume", "résumé", "summary"), 1000), lessons));
            }
        }
        if (modules.isEmpty()) {
            return new Result(null, rejected);
        }
        String title = line(text(root, "title", "titre", "name"), 200);
        if (title == null) {
            title = line(fallbackTitle, 200);
        }
        if (title == null) {
            return new Result(null, rejected);
        }
        var outline = new CourseOutlineDto(title,
                line(text(root, "shortDescription", "short_description", "accroche", "tagline", "subtitle"), 500),
                clean(text(root, "description", "presentation", "présentation"), 5000),
                level,
                strings(first(root, "objectives", "objectifs", "goals"), MAX_OBJECTIVES, 200),
                strings(first(root, "skills", "competences", "compétences", "tags"), MAX_SKILLS, 40),
                modules, model);
        return new Result(outline, rejected);
    }

    /** A list of short texts: trimmed, without duplicates, {@code max} at most; longer ones are left out. */
    private static List<String> strings(JsonNode node, int max, int maxLength) {
        List<String> out = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return out;
        }
        Set<String> seen = new HashSet<>();
        for (JsonNode item : node) {
            String value = line(item.isTextual() ? item.asText() : text(item, "text", "title", "name"), Integer.MAX_VALUE);
            if (value != null && value.length() <= maxLength && out.size() < max && seen.add(key(value))) {
                out.add(value.replace(",", " "));
            }
        }
        return out;
    }

    private static JsonNode readJson(String answer, ObjectMapper json) {
        if (answer == null) {
            return null;
        }
        // Tolerate a ```json fence or a sentence around the object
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
        if (node == null) {
            return null;
        }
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
        String s = value.strip().replaceAll("[ \\t]+", " ");
        if (s.isEmpty()) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    /** Same as {@link #clean}, on one line: for titles and short texts. */
    private static String line(String value, int max) {
        return clean(value == null ? null : value.replaceAll("\\s+", " "), max);
    }

    /** Comparison key: lower case, no accents, no punctuation. */
    private static String key(String text) {
        String s = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }
}
