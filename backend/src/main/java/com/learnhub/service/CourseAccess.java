package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentAccess;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.PaymentStatus;
import com.learnhub.domain.Role;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Component;

/**
 * Who may see or change a course. Every rule about course access lives here so that
 * resources and services stay consistent.
 *
 * <ul>
 *   <li>Edit: the course trainer, or an administrator</li>
 *   <li>See the course page: anyone when published, editors otherwise</li>
 *   <li>Open a lesson: editors; otherwise the course must be published and the lesson
 *       must be a free preview or the user must be able to learn in the course</li>
 *   <li>Learn in a paid course: enrolled, and bought it, or Premium for an enrollment made through Premium.
 *       Learners enrolled before the course became paid keep their access.</li>
 * </ul>
 */
@Component
public class CourseAccess {

    private final EnrollmentRepository enrollments;
    private final PurchaseRepository purchases;
    private final PremiumService premium;

    public CourseAccess(EnrollmentRepository enrollments, PurchaseRepository purchases, PremiumService premium) {
        this.enrollments = enrollments;
        this.purchases = purchases;
        this.premium = premium;
    }

    public boolean canEdit(Course course, AppUserPrincipal user) {
        return user != null && (user.role() == Role.ADMIN || course.getTrainer().getId().equals(user.id()));
    }

    public void requireEdit(Course course, AppUserPrincipal user) {
        if (!canEdit(course, user)) {
            throw ApiException.forbidden("Seul le formateur de ce cours peut le modifier");
        }
    }

    public boolean canView(Course course, AppUserPrincipal user) {
        return course.getStatus() == CourseStatus.PUBLISHED || canEdit(course, user);
    }

    public boolean isEnrolled(Course course, AppUserPrincipal user) {
        return user != null && enrollments.existsByUserIdAndCourseId(user.id(), course.getId());
    }

    public boolean canOpenLesson(Lesson lesson, AppUserPrincipal user) {
        Course course = lesson.getModule().getCourse();
        if (canEdit(course, user)) {
            return true;
        }
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            return false;
        }
        return lesson.isPreview() || canLearn(course, user);
    }

    public boolean purchased(Course course, AppUserPrincipal user) {
        return user != null && purchases.existsByUserIdAndCourseIdAndStatus(user.id(), course.getId(), PaymentStatus.PAID);
    }

    public boolean premium(AppUserPrincipal user) {
        return user != null && premium.isActive(user.id());
    }

    /** May enroll now: free course, or bought, or Premium. */
    public boolean canEnroll(Course course, AppUserPrincipal user) {
        return !course.isPaid() || purchased(course, user) || premium(user);
    }

    /** Enrolled and allowed to follow the lessons, quizzes and tutor of the course. */
    public boolean canLearn(Course course, AppUserPrincipal user) {
        if (user == null) {
            return false;
        }
        if (canEdit(course, user)) {
            return true;
        }
        Enrollment enrollment = enrollments.findByUserIdAndCourseId(user.id(), course.getId()).orElse(null);
        if (enrollment == null) {
            return false;
        }
        if (!course.isPaid() || enrollment.getAccess() != EnrollmentAccess.PREMIUM) {
            // Free course, bought course, or enrolled before the course became paid
            return true;
        }
        return premium(user) || purchased(course, user);
    }
}
