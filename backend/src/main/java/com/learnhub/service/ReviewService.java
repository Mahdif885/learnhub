package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseReview;
import com.learnhub.domain.Enrollment;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.PageDto;
import com.learnhub.dto.review.AdminReviewDto;
import com.learnhub.dto.review.RatingDto;
import com.learnhub.dto.review.ReviewDto;
import com.learnhub.dto.review.ReviewListDto;
import com.learnhub.dto.review.ReviewRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.CourseReviewRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Course ratings and reviews.
 *
 * <ul>
 *   <li>Only enrolled learners who started the course (progress above 0 %) can review it: every review
 *       comes from someone who actually followed the course.</li>
 *   <li>One review per learner and course, which they can change or delete.</li>
 *   <li>The trainer is notified of each new review.</li>
 * </ul>
 */
@Service
@Transactional
public class ReviewService {

    private static final int PAGE_SIZE = 20;

    private final CourseReviewRepository reviews;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseAccess access;
    private final RealtimeNotifier notifier;

    public ReviewService(CourseReviewRepository reviews, CourseRepository courses, EnrollmentRepository enrollments,
                         UserRepository users, CourseAccess access, RealtimeNotifier notifier) {
        this.reviews = reviews;
        this.courses = courses;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.notifier = notifier;
    }

    /** Average and count, for course cards and pages. */
    @Transactional(readOnly = true)
    public RatingDto rating(Long courseId) {
        return RatingDto.fromStats(reviews.stats(courseId));
    }

    @Transactional(readOnly = true)
    public ReviewListDto list(Long courseId, AppUserPrincipal user) {
        Course course = visibleCourse(courseId, user);
        Long userId = user == null ? null : user.id();
        List<Long> distribution = new ArrayList<>(Collections.nCopies(5, 0L));
        for (Object[] row : reviews.distribution(courseId)) {
            int rating = ((Number) row[0]).intValue();
            if (rating >= 1 && rating <= 5) {
                distribution.set(rating - 1, ((Number) row[1]).longValue());
            }
        }
        RatingDto rating = rating(courseId);
        List<ReviewDto> items = reviews.latest(courseId, PageRequest.of(0, PAGE_SIZE)).stream()
                .map(r -> ReviewDto.from(r, userId)).toList();
        ReviewDto mine = userId == null ? null
                : reviews.findByCourseIdAndUserId(courseId, userId).map(r -> ReviewDto.from(r, userId)).orElse(null);
        String reason = user == null ? null : whyNot(course, user);
        return new ReviewListDto(rating.average(), rating.count(), distribution, items, mine,
                user != null && reason == null, reason);
    }

    public ReviewDto save(Long courseId, ReviewRequest request, AppUserPrincipal user) {
        Course course = visibleCourse(courseId, user);
        String reason = whyNot(course, user);
        if (reason != null) {
            throw ApiException.forbidden(reason);
        }
        Optional<CourseReview> existing = reviews.findByCourseIdAndUserId(courseId, user.id());
        CourseReview review = existing.orElseGet(() -> {
            CourseReview r = new CourseReview();
            r.setCourse(course);
            r.setUser(users.getReferenceById(user.id()));
            return r;
        });
        review.setRating(request.rating());
        review.setComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().strip());
        reviews.save(review);

        if (existing.isEmpty()) {
            String trainerEmail = course.getTrainer().getEmail();
            var message = NotificationMessage.of("REVIEW_CREATED", "Nouvel avis",
                    ReviewDto.from(review, null).authorName() + " a donné " + request.rating() + "/5 à « " + course.getTitle() + " »",
                    Map.of("courseId", course.getId(), "courseSlug", course.getSlug(), "rating", request.rating()));
            AfterCommit.run(() -> notifier.notifyUser(trainerEmail, message));
        }
        return ReviewDto.from(review, user.id());
    }

    public void delete(Long courseId, AppUserPrincipal user) {
        reviews.findByCourseIdAndUserId(courseId, user.id()).ifPresent(reviews::delete);
    }

    // ------------------------------------------------------------------ moderation (admin)

    /** Every review, newest first; {@code query} searches the comment, the course title and the author's name. */
    @Transactional(readOnly = true)
    public PageDto<AdminReviewDto> moderation(String query, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.badRequest("page doit être >= 0 et size entre 1 et 100");
        }
        String like = query == null || query.isBlank() ? null : "%" + query.trim().toLowerCase(java.util.Locale.ROOT) + "%";
        var pageable = PageRequest.of(page, size);
        return PageDto.of(like == null ? reviews.moderation(pageable) : reviews.moderation(like, pageable), AdminReviewDto::from);
    }

    /** Removes a review that breaks the rules; its author is told why. */
    public void remove(Long reviewId, String reason) {
        CourseReview review = reviews.findById(reviewId).orElseThrow(() -> ApiException.notFound("Avis introuvable"));
        String authorEmail = review.getUser().getEmail();
        String courseTitle = review.getCourse().getTitle();
        reviews.delete(review);
        String why = reason == null || reason.isBlank() ? "" : " Motif : " + reason.strip();
        var message = NotificationMessage.of("REVIEW_REMOVED", "Avis retiré",
                "Votre avis sur « " + courseTitle + " » a été retiré par la modération." + why,
                Map.of("courseSlug", review.getCourse().getSlug()));
        AfterCommit.run(() -> notifier.notifyUser(authorEmail, message));
    }

    // ------------------------------------------------------------------ rules

    private Course visibleCourse(Long courseId, AppUserPrincipal user) {
        return courses.findById(courseId)
                .filter(c -> access.canView(c, user))
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
    }

    /** Null when the user may review the course, otherwise the reason, for the interface. */
    private String whyNot(Course course, AppUserPrincipal user) {
        if (course.getTrainer().getId().equals(user.id())) {
            return "Vous ne pouvez pas noter votre propre cours";
        }
        Optional<Enrollment> enrollment = enrollments.findByUserIdAndCourseId(user.id(), course.getId());
        if (enrollment.isEmpty()) {
            return "Inscrivez-vous à ce cours pour pouvoir le noter";
        }
        if (enrollment.get().getProgressPercent() <= 0) {
            return "Terminez au moins une leçon avant de donner votre avis";
        }
        return null;
    }
}
