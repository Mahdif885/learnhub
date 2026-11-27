package com.learnhub.dto.dashboard;

import java.util.List;

/** Platform-wide figures for administrators. */
public record AdminStatsDto(
        long learners,
        long trainers,
        long admins,
        long disabledUsers,
        long publishedCourses,
        long draftCourses,
        long enrollments,
        long completions,
        long certificates,
        long quizAttempts,
        List<WeekCount> signupsPerWeek,
        List<WeekCount> enrollmentsPerWeek,
        long revenueCents,
        long premiumSubscribers
) {}
