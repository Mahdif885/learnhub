package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.Quiz;
import com.learnhub.dto.dashboard.CourseFunnelDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonProgressRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Drop-off statistics of a course: for each lesson and quiz, in course order, how many learners reached it,
 * finished it, and stopped there. A learner "stopped" at the last step they touched when they have not finished
 * the course and have not come back for {@link DashboardService#INACTIVE_AFTER}.
 */
@Service
@Transactional(readOnly = true)
public class CourseFunnelService {

    private final CourseRepository courses;
    private final CourseAccess access;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository lessonProgress;
    private final QuizAttemptRepository quizAttempts;

    public CourseFunnelService(CourseRepository courses, CourseAccess access, EnrollmentRepository enrollments,
                               LessonProgressRepository lessonProgress, QuizAttemptRepository quizAttempts) {
        this.courses = courses;
        this.access = access;
        this.enrollments = enrollments;
        this.lessonProgress = lessonProgress;
        this.quizAttempts = quizAttempts;
    }

    public CourseFunnelDto funnel(Long courseId, AppUserPrincipal user) {
        Course course = courses.findById(courseId).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        access.requireEdit(course, user);

        List<Enrollment> all = enrollments.findByCourseId(courseId);
        Instant cutoff = Instant.now().minus(DashboardService.INACTIVE_AFTER);
        Map<Long, Long> enrollmentOfUser = new HashMap<>();
        Set<Long> stalled = new HashSet<>(); // enrollment ids
        for (Enrollment e : all) {
            enrollmentOfUser.put(e.getUser().getId(), e.getId());
            Instant last = e.getLastAccessedAt() != null ? e.getLastAccessedAt() : e.getCreatedAt();
            if (e.getStatus() != EnrollmentStatus.COMPLETED && last != null && last.isBefore(cutoff)) {
                stalled.add(e.getId());
            }
        }

        // Per step: who reached it, who completed it; per enrollment: the last step touched
        Map<String, Set<Long>> reached = new HashMap<>();
        Map<String, Set<Long>> completed = new HashMap<>();
        Map<Long, long[]> timeOnLesson = new HashMap<>(); // lessonId -> [sum, count]
        Map<Long, String> lastStep = new HashMap<>();
        Map<Long, Instant> lastAt = new HashMap<>();

        for (Object[] row : lessonProgress.funnelRows(courseId)) {
            String key = "L" + row[0];
            Long enrollmentId = (Long) row[1];
            reached.computeIfAbsent(key, k -> new HashSet<>()).add(enrollmentId);
            if (Boolean.TRUE.equals(row[2])) {
                completed.computeIfAbsent(key, k -> new HashSet<>()).add(enrollmentId);
            }
            int seconds = ((Number) row[3]).intValue();
            if (seconds > 0) {
                long[] t = timeOnLesson.computeIfAbsent((Long) row[0], k -> new long[2]);
                t[0] += seconds;
                t[1]++;
            }
            touch(lastStep, lastAt, enrollmentId, key, (Instant) row[4]);
        }
        for (Object[] row : quizAttempts.funnelRows(courseId)) {
            Long enrollmentId = enrollmentOfUser.get((Long) row[1]);
            if (enrollmentId == null) {
                continue; // a trainer trying their own quiz
            }
            String key = "Q" + row[0];
            reached.computeIfAbsent(key, k -> new HashSet<>()).add(enrollmentId);
            if (Boolean.TRUE.equals(row[2])) {
                completed.computeIfAbsent(key, k -> new HashSet<>()).add(enrollmentId);
            }
            touch(lastStep, lastAt, enrollmentId, key, (Instant) row[3]);
        }

        Map<String, Long> stoppedAt = new HashMap<>();
        for (Long enrollmentId : stalled) {
            String key = lastStep.get(enrollmentId);
            if (key != null) {
                stoppedAt.merge(key, 1L, Long::sum);
            }
        }

        List<CourseFunnelDto.Step> steps = new ArrayList<>();
        for (CourseModule module : course.getModules()) {
            for (Lesson lesson : module.getLessons()) {
                String key = "L" + lesson.getId();
                long[] t = timeOnLesson.get(lesson.getId());
                steps.add(new CourseFunnelDto.Step("LESSON", lesson.getId(), lesson.getTitle(), module.getTitle(),
                        size(reached, key), size(completed, key), t == null ? null : Math.round((double) t[0] / t[1]),
                        stoppedAt.getOrDefault(key, 0L)));
            }
            for (Quiz quiz : module.getQuizzes()) {
                String key = "Q" + quiz.getId();
                steps.add(new CourseFunnelDto.Step("QUIZ", quiz.getId(), quiz.getTitle(), module.getTitle(),
                        size(reached, key), size(completed, key), null, stoppedAt.getOrDefault(key, 0L)));
            }
        }

        long finished = all.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count();
        return new CourseFunnelDto(course.getId(), course.getTitle(), all.size(), finished, stalled.size(),
                (int) DashboardService.INACTIVE_AFTER.toDays(), steps);
    }

    private static void touch(Map<Long, String> lastStep, Map<Long, Instant> lastAt, Long enrollmentId, String key, Instant at) {
        if (at == null) {
            return;
        }
        Instant previous = lastAt.get(enrollmentId);
        if (previous == null || at.isAfter(previous)) {
            lastAt.put(enrollmentId, at);
            lastStep.put(enrollmentId, key);
        }
    }

    private static long size(Map<String, Set<Long>> map, String key) {
        Set<Long> set = map.get(key);
        return set == null ? 0 : set.size();
    }
}
