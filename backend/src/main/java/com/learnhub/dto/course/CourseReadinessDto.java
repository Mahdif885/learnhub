package com.learnhub.dto.course;

import java.util.List;

/**
 * "Prêt à publier ?": what a draft course has and what it still lacks.
 *
 * @param canPublish every required point is done
 * @param done       points done, out of {@code total}
 */
public record CourseReadinessDto(boolean canPublish, int done, int total, List<Item> items) {

    /**
     * @param key      HAS_LESSON, MEDIA_COMPLETE (both required), SHORT_DESCRIPTION, DESCRIPTION, COVER, CATEGORY,
     *                 OBJECTIVES, QUIZ, PREVIEW
     * @param required the course cannot be published without it
     */
    public record Item(String key, boolean required, boolean done) {}

    public static CourseReadinessDto of(List<Item> items) {
        return new CourseReadinessDto(items.stream().allMatch(i -> i.done() || !i.required()),
                (int) items.stream().filter(Item::done).count(), items.size(), items);
    }
}
