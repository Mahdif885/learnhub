package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonProgress;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.QuizAttempt;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.course.CourseProgressDto;
import com.learnhub.dto.course.LessonProgressDto;
import com.learnhub.dto.course.ProgressUpdateDto;
import com.learnhub.dto.course.ProgressUpdateRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonProgressRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Learner progress.
 *
 * <p>A course is made of items: its lessons, completed by the learner, and its quizzes, passed at
 * least once. Progress is the share of items done. At 100 % the enrollment becomes COMPLETED (once,
 * and for good: adding a lesson later does not take a finished course away from the learner).</p>
 *
 * <p>Completing a course issues its certificate ({@link CertificateService}).</p>
 *
 * <p>Every change is pushed over WebSocket: the trainer's course activity topic receives lesson
 * completions; the learner and the trainer are told personally when a course is finished.</p>
 */
@Service
@Transactional
public class ProgressService {

    private final EnrollmentRepository enrollments;
    private final LessonRepository lessons;
    private final LessonProgressRepository lessonProgress;
    private final QuizAttemptRepository quizAttempts;
    private final CourseAccess access;
    private final RealtimeNotifier notifier;
    private final CertificateService certificates;

    public ProgressService(EnrollmentRepository enrollments, LessonRepository lessons, LessonProgressRepository lessonProgress,
                           QuizAttemptRepository quizAttempts, CourseAccess access, RealtimeNotifier notifier,
                           CertificateService certificates) {
        this.enrollments = enrollments;
        this.lessons = lessons;
        this.lessonProgress = lessonProgress;
        this.quizAttempts = quizAttempts;
        this.access = access;
        this.notifier = notifier;
        this.certificates = certificates;
    }

    /** PUT /lessons/{id}/progress: video position, time spent, completed or not. */
    public ProgressUpdateDto update(Long lessonId, ProgressUpdateRequest request, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        Course course = lesson.getModule().getCourse();
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Inscrivez-vous au cours pour accéder à cette leçon");
        }
        Enrollment enrollment = enrollments.findByUserIdAndCourseId(user.id(), course.getId())
                .orElseThrow(() -> ApiException.forbidden("La progression n'est suivie que pour les apprenants inscrits"));

        LessonProgress progress = lessonProgress.findByEnrollmentIdAndLessonId(enrollment.getId(), lessonId)
                .orElseGet(() -> lessonProgress.save(new LessonProgress(enrollment, lesson)));

        if (request.positionSeconds() != null) {
            progress.setLastPositionSeconds(request.positionSeconds());
        }
        if (request.secondsSpent() != null) {
            progress.setTimeSpentSeconds(progress.getTimeSpentSeconds() + request.secondsSpent());
        }
        boolean newlyCompleted = false;
        if (Boolean.TRUE.equals(request.completed()) && !progress.isCompleted()) {
            progress.setCompleted(true);
            progress.setCompletedAt(Instant.now());
            newlyCompleted = true;
        } else if (Boolean.FALSE.equals(request.completed()) && progress.isCompleted()) {
            progress.setCompleted(false);
            progress.setCompletedAt(null);
        }
        enrollment.setLastAccessedAt(Instant.now());
        enrollment.setLastLessonId(lessonId);

        CourseProgressDto courseProgress = refresh(enrollment);
        if (newlyCompleted) {
            var message = NotificationMessage.of("LESSON_COMPLETED", "Leçon terminée",
                    enrollment.getUser().getFullName() + " a terminé « " + lesson.getTitle() + " »",
                    Map.of("courseId", course.getId(), "lessonId", lessonId, "learnerId", user.id(),
                            "percent", courseProgress.percent()));
            Long courseId = course.getId();
            AfterCommit.run(() -> notifier.publishCourseActivity(courseId, message));
        }
        return new ProgressUpdateDto(toDto(progress), courseProgress);
    }

    /** Called when a quiz attempt is graded: a passed quiz counts as a completed item. */
    public void onQuizGraded(QuizAttempt attempt) {
        if (!Boolean.TRUE.equals(attempt.getPassed())) {
            return;
        }
        Course course = attempt.getQuiz().getModule().getCourse();
        enrollments.findByUserIdAndCourseId(attempt.getUser().getId(), course.getId()).ifPresent(this::refresh);
    }

    /** Recomputes and stores the percentage; completes the enrollment when everything is done. */
    public CourseProgressDto refresh(Enrollment enrollment) {
        Computed c = compute(enrollment);
        enrollment.setProgressPercent(c.percent());
        if (c.total() > 0 && c.done() == c.total() && enrollment.getStatus() == EnrollmentStatus.ACTIVE) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(Instant.now());
            notifyCourseCompleted(enrollment);
            certificates.issue(enrollment);
        }
        return toDto(enrollment, c);
    }

    /** Current progress, without saving anything (safe in read-only transactions). */
    @Transactional(readOnly = true)
    public CourseProgressDto courseProgress(Enrollment enrollment) {
        return toDto(enrollment, compute(enrollment));
    }

    @Transactional(readOnly = true)
    public LessonProgressDto lessonProgress(Enrollment enrollment, Long lessonId) {
        return lessonProgress.findByEnrollmentIdAndLessonId(enrollment.getId(), lessonId)
                .map(ProgressService::toDto)
                .orElse(new LessonProgressDto(lessonId, false, 0, 0));
    }

    // ---------------------------------------------------------------- computation

    private record Computed(List<Long> lessonIds, Set<Long> completed, Set<Long> passed, int done, int total, double percent) {}

    private Computed compute(Enrollment enrollment) {
        Course course = enrollment.getCourse();
        List<Long> lessonIds = course.getModules().stream()
                .flatMap(m -> m.getLessons().stream())
                .map(Lesson::getId)
                .toList();
        Set<Long> quizIds = new HashSet<>();
        for (CourseModule module : course.getModules()) {
            module.getQuizzes().stream().map(Quiz::getId).forEach(quizIds::add);
        }
        Set<Long> completed = new HashSet<>(lessonProgress.completedLessonIds(enrollment.getId()));
        completed.retainAll(lessonIds);
        Set<Long> passed = new HashSet<>(quizAttempts.passedQuizIds(enrollment.getUser().getId(), course.getId()));
        passed.retainAll(quizIds);

        int total = lessonIds.size() + quizIds.size();
        int done = completed.size() + passed.size();
        double percent = total == 0 ? 0 : Math.round(1000.0 * done / total) / 10.0;
        return new Computed(lessonIds, completed, passed, done, total, percent);
    }

    /** The last lesson opened if it still exists, else the first lesson not completed, else the first. */
    private static Long resumeLessonId(Enrollment enrollment, Computed c) {
        if (enrollment.getLastLessonId() != null && c.lessonIds().contains(enrollment.getLastLessonId())) {
            return enrollment.getLastLessonId();
        }
        return c.lessonIds().stream()
                .filter(id -> !c.completed().contains(id))
                .findFirst()
                .orElse(c.lessonIds().isEmpty() ? null : c.lessonIds().get(0));
    }

    /** Lesson to open with "Continuer" from "Mes cours". */
    @Transactional(readOnly = true)
    public Long resumeLessonId(Enrollment enrollment) {
        return resumeLessonId(enrollment, compute(enrollment));
    }

    private static CourseProgressDto toDto(Enrollment enrollment, Computed c) {
        return new CourseProgressDto(c.percent(), enrollment.getStatus(), c.done(), c.total(),
                c.completed().stream().sorted().toList(), c.passed().stream().sorted().toList(),
                resumeLessonId(enrollment, c), enrollment.getCompletedAt());
    }

    private static LessonProgressDto toDto(LessonProgress p) {
        return new LessonProgressDto(p.getLesson().getId(), p.isCompleted(), p.getLastPositionSeconds(), p.getTimeSpentSeconds());
    }

    private void notifyCourseCompleted(Enrollment enrollment) {
        Course course = enrollment.getCourse();
        String learnerEmail = enrollment.getUser().getEmail();
        String learnerName = enrollment.getUser().getFullName();
        String trainerEmail = course.getTrainer().getEmail();
        Long courseId = course.getId();
        Map<String, Object> data = Map.of("courseId", courseId, "learnerId", enrollment.getUser().getId());
        var toLearner = NotificationMessage.of("COURSE_COMPLETED", "Cours terminé",
                "Félicitations, vous avez terminé « " + course.getTitle() + " »", data);
        var toTrainer = NotificationMessage.of("COURSE_COMPLETED", "Cours terminé",
                learnerName + " a terminé « " + course.getTitle() + " »", data);
        AfterCommit.run(() -> {
            notifier.notifyUser(learnerEmail, toLearner);
            notifier.notifyUser(trainerEmail, toTrainer);
            notifier.publishCourseActivity(courseId, toTrainer);
        });
    }
}
