package com.learnhub.dto.review;

import com.learnhub.domain.CourseReview;

import java.time.Instant;

/** A review as the moderation list shows it: who wrote it (with the e-mail, for admins only) and on which course. */
public record AdminReviewDto(Long id, int rating, String comment, String authorName, String authorEmail,
                             Long courseId, String courseTitle, String courseSlug, Instant updatedAt) {

    public static AdminReviewDto from(CourseReview r) {
        return new AdminReviewDto(r.getId(), r.getRating(), r.getComment(), r.getUser().getFullName(), r.getUser().getEmail(),
                r.getCourse().getId(), r.getCourse().getTitle(), r.getCourse().getSlug(), r.getUpdatedAt());
    }
}
