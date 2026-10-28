package com.learnhub.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** URL-friendly identifiers: "Introduction à React !" becomes "introduction-a-react". */
public final class Slugs {

    private static final int MAX_LENGTH = 200;

    private Slugs() {
    }

    public static String slugify(String text) {
        String ascii = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+)|(-+$)", "");
        if (slug.length() > MAX_LENGTH) {
            slug = slug.substring(0, MAX_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "cours" : slug;
    }

    /** Appends -2, -3... until {@code taken} returns false. */
    public static String unique(String text, Predicate<String> taken) {
        String base = slugify(text);
        String candidate = base;
        int suffix = 2;
        while (taken.test(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }
}
