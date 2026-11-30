package com.learnhub.dto.dashboard;

import com.learnhub.domain.CourseStatus;
import com.learnhub.dto.liveclass.LiveClassDto;

import java.time.Instant;
import java.util.List;

/**
 * Trainer home page: their courses (all courses for an admin) and how learners are doing.
 *
 * @param upcomingClasses virtual classes to come in these courses, soonest first (the "À faire" block)
 */
public record TrainerDashboardDto(
        Totals totals,
        List<CourseStats> courses,
        List<InactiveLearner> inactiveLearners,
        List<WeekCount> enrollmentsPerWeek,
        List<LiveClassDto> upcomingClasses
) {
    /**
     * @param learners        distinct learners enrolled in at least one course
     * @param averageProgress average progress of all enrollments, null without enrollment
     * @param quizPassRate    share of graded quiz attempts that passed, null without attempt
     */
    /** @param sales paid purchases of these courses, {@code revenueCents} their total */
    public record Totals(int courses, int publishedCourses, int learners, int enrollments, int completions,
                         Double averageProgress, Double quizPassRate, long sales, long revenueCents) {}

    /**
     * @param activeLast7Days learners who opened the course during the last 7 days
     * @param completionRate  share of enrollments completed (0-100)
     */
    public record CourseStats(Long id, String title, String slug, CourseStatus status, int enrollments,
                              int activeLast7Days, Double averageProgress, Double completionRate,
                              Double quizPassRate, Double averageQuizScore) {}

    /** A learner who has not opened a course in progress for more than 7 days. */
    public record InactiveLearner(String learnerName, String learnerEmail, Long courseId, String courseTitle,
                                  String courseSlug, double progressPercent, Instant lastAccessedAt) {}
}
