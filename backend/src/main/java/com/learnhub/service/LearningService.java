package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentAccess;
import com.learnhub.domain.Lesson;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.dto.course.LessonDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** The learner side: enrolling in a course and opening its lessons. */
@Service
@Transactional
public class LearningService {

    private final CourseRepository courses;
    private final LessonRepository lessons;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseAccess access;
    private final CourseMapper mapper;
    private final RealtimeNotifier notifier;
    private final ProgressService progress;

    public LearningService(CourseRepository courses, LessonRepository lessons, EnrollmentRepository enrollments,
                           UserRepository users, CourseAccess access, CourseMapper mapper, RealtimeNotifier notifier,
                           ProgressService progress) {
        this.courses = courses;
        this.lessons = lessons;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.mapper = mapper;
        this.notifier = notifier;
        this.progress = progress;
    }

    /** Result of an enrollment: {@code created} is false when the learner was already enrolled. */
    public record EnrollResult(EnrollmentDto enrollment, boolean created) {}

    public EnrollResult enroll(Long courseId, AppUserPrincipal learner) {
        Course course = courses.findById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));

        var existing = enrollments.findByUserIdAndCourseId(learner.id(), courseId);
        if (existing.isPresent()) {
            return new EnrollResult(mapper.enrollment(existing.get(), progress.resumeLessonId(existing.get())), false);
        }
        EnrollmentAccess grant = EnrollmentAccess.FREE;
        if (course.isPaid()) {
            if (access.purchased(course, learner)) {
                grant = EnrollmentAccess.PURCHASE;
            } else if (access.premium(learner)) {
                grant = EnrollmentAccess.PREMIUM;
            } else {
                throw new ApiException(Response.Status.PAYMENT_REQUIRED,
                        "Ce cours est payant : achetez-le ou passez à Premium pour vous inscrire");
            }
        }
        Enrollment newEnrollment = new Enrollment(users.getReferenceById(learner.id()), course);
        newEnrollment.setAccess(grant);
        Enrollment enrollment = enrollments.save(newEnrollment);

        String learnerName = enrollment.getUser().getFullName();
        String trainerEmail = course.getTrainer().getEmail();
        var message = NotificationMessage.of("ENROLLMENT_CREATED", "Nouvelle inscription",
                learnerName + " s'est inscrit à « " + course.getTitle() + " »",
                Map.of("courseId", course.getId(), "learnerId", learner.id()));
        AfterCommit.run(() -> {
            notifier.notifyUser(trainerEmail, message);
            notifier.publishCourseActivity(course.getId(), message);
        });
        return new EnrollResult(mapper.enrollment(enrollment, progress.resumeLessonId(enrollment)), true);
    }

    /** My courses, with progress recomputed (the trainer may have added lessons since the last visit). */
    public List<EnrollmentDto> myEnrollments(AppUserPrincipal learner) {
        return enrollments.findByUserIdOrderByLastAccessedAtDesc(learner.id()).stream()
                .map(e -> mapper.enrollment(e, progress.refresh(e).resumeLessonId()))
                .toList();
    }

    /**
     * Opens a lesson: 404 when it does not exist, 403 when the user may not follow it.
     * For enrolled learners, also records the access so "Mes cours" lists the most recent first.
     */
    public LessonDto openLesson(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Inscrivez-vous au cours pour accéder à cette leçon");
        }
        var enrollment = enrollments.findByUserIdAndCourseId(user.id(), lesson.getModule().getCourse().getId());
        if (enrollment.isEmpty()) {
            return mapper.lesson(lesson);
        }
        Enrollment e = enrollment.get();
        e.setLastAccessedAt(Instant.now());
        e.setLastLessonId(lessonId);
        return mapper.lesson(lesson, progress.lessonProgress(e, lessonId));
    }
}
