package com.learnhub.dto.dashboard;

import java.util.List;

/**
 * Where the learners of a course go and where they stop: every lesson and quiz in course order,
 * with how many reached it, finished it, and stopped there (inactive for a week, course not finished).
 */
public record CourseFunnelDto(Long courseId, String courseTitle, long enrolled, long finished, long inactive,
                              int inactiveAfterDays, List<Step> steps) {

    /** {@code kind} is LESSON or QUIZ; {@code averageSeconds} is the mean time on a lesson, null for a quiz or no data. */
    public record Step(String kind, Long id, String title, String moduleTitle, long reached, long completed,
                       Long averageSeconds, long stoppedHere) {}
}
