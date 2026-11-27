package com.learnhub.dto.review;

import com.learnhub.domain.CourseReview;

import java.time.Instant;

/**
 * @param authorName first name and initial of the last name, never the e-mail
 * @param mine       written by the current user
 */
public record ReviewDto(Long id, String authorName, int rating, String comment, Instant createdAt, Instant updatedAt,
                        boolean mine) {

    public static ReviewDto from(CourseReview r, Long currentUserId) {
        String last = r.getUser().getLastName();
        String name = r.getUser().getFirstName() + (last == null || last.isBlank() ? "" : " " + last.charAt(0) + ".");
        return new ReviewDto(r.getId(), name, r.getRating(), r.getComment(), r.getCreatedAt(), r.getUpdatedAt(),
                r.getUser().getId().equals(currentUserId));
    }
}
