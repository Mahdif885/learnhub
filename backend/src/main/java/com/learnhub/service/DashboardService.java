package com.learnhub.service;

import com.learnhub.domain.AttemptStatus;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import com.learnhub.domain.QuizAttempt;
import com.learnhub.domain.Role;
import com.learnhub.dto.certificate.CertificateDto;
import com.learnhub.dto.course.CourseProgressDto;
import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.dto.dashboard.CourseLearnerDto;
import com.learnhub.dto.dashboard.LearnerDashboardDto;
import com.learnhub.dto.dashboard.TrainerDashboardDto;
import com.learnhub.dto.dashboard.WeekCount;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CertificateRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonProgressRepository;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/** Figures for the learner and trainer home pages, and the list of a course's learners. */
@Service
@Transactional
public class DashboardService {

    static final Duration INACTIVE_AFTER = Duration.ofDays(7);
    static final int WEEKS = 8;

    private final LearningService learning;
    private final CertificateService certificates;
    private final ProgressService progress;
    private final CourseAccess access;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository lessonProgress;
    private final QuizAttemptRepository quizAttempts;
    private final CertificateRepository certificateRepository;
    private final PurchaseRepository purchases;
    private final LiveClassService liveClasses;

    public DashboardService(LearningService learning, CertificateService certificates, ProgressService progress,
                            CourseAccess access, CourseRepository courses, EnrollmentRepository enrollments,
                            LessonProgressRepository lessonProgress, QuizAttemptRepository quizAttempts,
                            CertificateRepository certificateRepository, PurchaseRepository purchases,
                            LiveClassService liveClasses) {
        this.liveClasses = liveClasses;
        this.learning = learning;
        this.certificates = certificates;
        this.progress = progress;
        this.access = access;
        this.courses = courses;
        this.enrollments = enrollments;
        this.lessonProgress = lessonProgress;
        this.quizAttempts = quizAttempts;
        this.certificateRepository = certificateRepository;
        this.purchases = purchases;
    }

    // ---------------------------------------------------------------- learner

    public LearnerDashboardDto learner(AppUserPrincipal user) {
        List<EnrollmentDto> mine = learning.myEnrollments(user); // most recently opened first, progress refreshed
        List<EnrollmentDto> active = mine.stream().filter(e -> e.status() == EnrollmentStatus.ACTIVE).toList();
        List<CertificateDto> certs = certificates.mine(user);

        List<Object[]> best = quizAttempts.bestPercentagesForUser(user.id());
        Double averageQuiz = best.isEmpty() ? null
                : round(best.stream().mapToDouble(r -> ((Number) r[1]).doubleValue()).average().orElse(0));

        var stats = new LearnerDashboardDto.Stats(active.size(), mine.size() - active.size(), certs.size(),
                lessonProgress.countCompletedByUser(user.id()), lessonProgress.totalTimeSpentByUser(user.id()), averageQuiz);

        var recent = quizAttempts.findTop5ByUserIdAndStatusNotOrderBySubmittedAtDesc(user.id(), AttemptStatus.IN_PROGRESS)
                .stream()
                .map(a -> {
                    Course course = a.getQuiz().getModule().getCourse();
                    return new LearnerDashboardDto.RecentAttempt(a.getQuiz().getId(), a.getQuiz().getTitle(), course.getTitle(),
                            course.getSlug(), a.getPercentage(), a.getPassed(), a.getSubmittedAt());
                })
                .toList();

        EnrollmentDto resume = active.stream().filter(e -> e.resumeLessonId() != null).findFirst().orElse(null);
        return new LearnerDashboardDto(resume, stats, active.stream().limit(4).toList(), recent,
                certs.stream().limit(3).toList());
    }

    // ---------------------------------------------------------------- trainer

    @Transactional(readOnly = true)
    public TrainerDashboardDto trainer(AppUserPrincipal user) {
        List<Course> mine = user.role() == Role.ADMIN
                ? courses.findAllByOrderByUpdatedAtDesc()
                : courses.findByTrainerIdOrderByUpdatedAtDesc(user.id());
        Instant now = Instant.now();
        Instant activeSince = now.minus(INACTIVE_AFTER);

        List<TrainerDashboardDto.CourseStats> stats = new ArrayList<>();
        List<Enrollment> all = new ArrayList<>();
        List<QuizAttempt> allAttempts = new ArrayList<>();

        for (Course course : mine) {
            List<Enrollment> list = enrollments.findByCourseId(course.getId());
            List<QuizAttempt> graded = quizAttempts.gradedForCourse(course.getId());
            all.addAll(list);
            allAttempts.addAll(graded);

            int active = (int) list.stream().filter(e -> e.getLastAccessedAt() != null && e.getLastAccessedAt().isAfter(activeSince)).count();
            Double avgProgress = list.isEmpty() ? null : round(list.stream().mapToDouble(Enrollment::getProgressPercent).average().orElse(0));
            Double completion = list.isEmpty() ? null
                    : round(100.0 * list.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count() / list.size());
            stats.add(new TrainerDashboardDto.CourseStats(course.getId(), course.getTitle(), course.getSlug(), course.getStatus(),
                    list.size(), active, avgProgress, completion, passRate(graded), averageScore(graded)));
        }

        Set<Long> learners = new HashSet<>();
        all.forEach(e -> learners.add(e.getUser().getId()));
        long[] sales = {0, 0};
        if (!mine.isEmpty()) {
            Object[] row = purchases.salesOfCourses(mine.stream().map(Course::getId).toList()).getFirst();
            sales[0] = ((Number) row[0]).longValue();
            sales[1] = ((Number) row[1]).longValue();
        }
        var totals = new TrainerDashboardDto.Totals(
                mine.size(),
                (int) mine.stream().filter(c -> c.getStatus() == CourseStatus.PUBLISHED).count(),
                learners.size(),
                all.size(),
                (int) all.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count(),
                all.isEmpty() ? null : round(all.stream().mapToDouble(Enrollment::getProgressPercent).average().orElse(0)),
                passRate(allAttempts),
                sales[0],
                sales[1]);

        var inactive = all.stream()
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .filter(e -> e.getLastAccessedAt() == null || e.getLastAccessedAt().isBefore(activeSince))
                .sorted(Comparator.comparing(Enrollment::getLastAccessedAt, Comparator.nullsFirst(Comparator.<Instant>naturalOrder())))
                .limit(10)
                .map(e -> new TrainerDashboardDto.InactiveLearner(e.getUser().getFullName(), e.getUser().getEmail(),
                        e.getCourse().getId(), e.getCourse().getTitle(), e.getCourse().getSlug(), e.getProgressPercent(),
                        e.getLastAccessedAt()))
                .toList();

        return new TrainerDashboardDto(totals, stats, inactive, perWeek(all.stream().map(Enrollment::getCreatedAt), WEEKS),
                liveClasses.hosted(user));
    }

    /** The "Apprenants" tab of a course: every learner with their progress. */
    @Transactional(readOnly = true)
    public List<CourseLearnerDto> courseLearners(Long courseId, AppUserPrincipal user) {
        Course course = courses.findById(courseId).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        access.requireEdit(course, user);
        return enrollments.findByCourseId(courseId).stream()
                .map(e -> {
                    CourseProgressDto p = progress.courseProgress(e);
                    int totalQuizzes = course.getModules().stream().mapToInt(m -> m.getQuizzes().size()).sum();
                    int totalLessons = p.totalItems() - totalQuizzes;
                    List<Object[]> best = quizAttempts.bestPercentages(e.getUser().getId(), courseId);
                    Double avgQuiz = best.isEmpty() ? null
                            : round(best.stream().mapToDouble(r -> ((Number) r[1]).doubleValue()).average().orElse(0));
                    String code = certificateRepository.findByEnrollmentId(e.getId()).map(com.learnhub.domain.Certificate::getCode).orElse(null);
                    return new CourseLearnerDto(e.getUser().getId(), e.getUser().getFullName(), e.getUser().getEmail(),
                            e.getCreatedAt(), e.getLastAccessedAt(), e.getStatus(), p.percent(),
                            p.completedLessonIds().size(), totalLessons, p.passedQuizIds().size(), totalQuizzes,
                            lessonProgress.totalTimeSpentByEnrollment(e.getId()), avgQuiz, code);
                })
                .sorted(Comparator.comparing(CourseLearnerDto::lastAccessedAt, Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
                .toList();
    }

    // ---------------------------------------------------------------- helpers

    /** Counts per week (Monday to Sunday, UTC) for the last {@code weeks} weeks, oldest first, empty weeks included. */
    static List<WeekCount> perWeek(Stream<Instant> instants, int weeks) {
        LocalDate thisWeek = LocalDate.now(ZoneOffset.UTC).with(DayOfWeek.MONDAY);
        LocalDate first = thisWeek.minusWeeks(weeks - 1L);
        long[] counts = new long[weeks];
        instants.filter(Objects::nonNull).forEach(instant -> {
            LocalDate week = instant.atZone(ZoneOffset.UTC).toLocalDate().with(DayOfWeek.MONDAY);
            long index = ChronoUnit.WEEKS.between(first, week);
            if (index >= 0 && index < weeks) {
                counts[(int) index]++;
            }
        });
        List<WeekCount> result = new ArrayList<>(weeks);
        for (int i = 0; i < weeks; i++) {
            result.add(new WeekCount(first.plusWeeks(i), counts[i]));
        }
        return result;
    }

    private static Double passRate(List<QuizAttempt> graded) {
        if (graded.isEmpty()) {
            return null;
        }
        return round(100.0 * graded.stream().filter(a -> Boolean.TRUE.equals(a.getPassed())).count() / graded.size());
    }

    private static Double averageScore(List<QuizAttempt> graded) {
        return graded.isEmpty() ? null : round(graded.stream().mapToDouble(QuizAttempt::getPercentage).average().orElse(0));
    }

    static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
