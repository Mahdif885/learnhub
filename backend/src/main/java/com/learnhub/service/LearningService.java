package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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

    public LearningService(CourseRepository courses, LessonRepository lessons, EnrollmentRepository enrollments,
                           UserRepository users, CourseAccess access, CourseMapper mapper, RealtimeNotifier notifier) {
        this.courses = courses;
        this.lessons = lessons;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.mapper = mapper;
        this.notifier = notifier;
    }

    /** Result of an enrollment: {@code created} is false when the learner was already enrolled. */
    public record EnrollResult(EnrollmentDto enrollment, boolean created) {}

    public EnrollResult enroll(Long courseId, AppUserPrincipal learner) {
        Course course = courses.findById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));

        var existing = enrollments.findByUserIdAndCourseId(learner.id(), courseId);
        if (existing.isPresent()) {
            return new EnrollResult(mapper.enrollment(existing.get()), false);
        }
        Enrollment enrollment = enrollments.save(new Enrollment(users.getReferenceById(learner.id()), course));

        String learnerName = enrollment.getUser().getFullName();
        String trainerEmail = course.getTrainer().getEmail();
        var message = NotificationMessage.of("ENROLLMENT_CREATED", "Nouvelle inscription",
                learnerName + " s'est inscrit à « " + course.getTitle() + " »",
                Map.of("courseId", course.getId(), "learnerId", learner.id()));
        afterCommit(() -> {
            notifier.notifyUser(trainerEmail, message);
            notifier.publishCourseActivity(course.getId(), message);
        });
        return new EnrollResult(mapper.enrollment(enrollment), true);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> myEnrollments(AppUserPrincipal learner) {
        return enrollments.findByUserIdOrderByLastAccessedAtDesc(learner.id()).stream()
                .map(mapper::enrollment)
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
        enrollments.findByUserIdAndCourseId(user.id(), lesson.getModule().getCourse().getId())
                .ifPresent(e -> e.setLastAccessedAt(Instant.now()));
        return mapper.lesson(lesson);
    }

    /** WebSocket messages are sent only once the data is really saved. */
    private static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
