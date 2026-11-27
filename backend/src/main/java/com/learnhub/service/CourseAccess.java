package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.Role;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.EnrollmentRepository;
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
 *       must be a free preview or the user must be enrolled</li>
 * </ul>
 */
@Component
public class CourseAccess {

    private final EnrollmentRepository enrollments;

    public CourseAccess(EnrollmentRepository enrollments) {
        this.enrollments = enrollments;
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
        return lesson.isPreview() || isEnrolled(course, user);
    }
}
