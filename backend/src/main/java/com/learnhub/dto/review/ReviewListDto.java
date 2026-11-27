package com.learnhub.dto.review;

import java.util.List;

/**
 * Ratings of a course.
 *
 * @param average      average rating, null without review
 * @param distribution number of reviews per rating, index 0 for 1 star up to index 4 for 5 stars
 * @param mine         the current user's review, if any
 * @param canReview    whether the current user may write or change a review
 * @param reason       why not, when {@code canReview} is false and the user is signed in
 */
public record ReviewListDto(Double average, long count, List<Long> distribution, List<ReviewDto> items, ReviewDto mine,
                            boolean canReview, String reason) {}
