package com.learnhub.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lists stored as text on a course: objectives one per line, skills separated by commas.
 * Kept as text columns: they are always read and written with the course, never queried one by one.
 */
public final class CourseTexts {

    private CourseTexts() {
    }

    public static String joinLines(List<String> lines) {
        String joined = String.join("\n", lines.stream().map(String::strip).filter(s -> !s.isEmpty()).toList());
        return joined.isEmpty() ? null : joined;
    }

    /** Trimmed, without duplicates (ignoring case), in the given order. */
    public static String joinSkills(List<String> skills) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> kept = skills.stream()
                .map(s -> s.replace(",", " ").strip())
                .filter(s -> !s.isEmpty() && seen.add(s.toLowerCase()))
                .toList();
        return kept.isEmpty() ? null : String.join(",", kept);
    }

    public static List<String> lines(String text) {
        return text == null ? List.of() : text.lines().map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    public static List<String> skills(String text) {
        return text == null ? List.of() : List.of(text.split(",")).stream().map(String::strip).filter(s -> !s.isEmpty()).toList();
    }
}
