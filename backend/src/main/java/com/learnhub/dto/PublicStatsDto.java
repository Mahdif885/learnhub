package com.learnhub.dto;

/** Platform figures shown on the public home page. Counts only, nothing personal. */
public record PublicStatsDto(long publishedCourses, long learners, long trainers, long certificates) {}
