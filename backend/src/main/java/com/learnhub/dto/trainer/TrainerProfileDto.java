package com.learnhub.dto.trainer;

import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.dto.review.ReviewDto;

import java.time.Instant;
import java.util.List;

/**
 * A trainer's public page.
 *
 * @param ratingAverage average of the ratings on their published courses; null without review
 * @param reviews       latest reviews with a comment, with the course they are about
 */
public record TrainerProfileDto(Long id, String firstName, String lastName, String bio, Instant memberSince,
                                long courseCount, long learners, Double ratingAverage, long ratingCount,
                                List<String> skills, List<CourseSummaryDto> courses, List<TrainerReviewDto> reviews) {

    public record TrainerReviewDto(ReviewDto review, String courseTitle, String courseSlug) {}
}
