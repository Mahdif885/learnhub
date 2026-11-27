package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.Lesson;
import com.learnhub.dto.MediaFileDto;
import com.learnhub.dto.course.CategoryDto;
import com.learnhub.dto.course.CourseDetailDto;
import com.learnhub.dto.course.CourseProgressDto;
import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.LessonProgressDto;
import com.learnhub.dto.course.LessonSummaryDto;
import com.learnhub.dto.course.ModuleDto;
import com.learnhub.dto.course.QuizSummaryDto;
import com.learnhub.dto.course.TrainerDto;
import com.learnhub.domain.CourseStatus;
import com.learnhub.dto.review.RatingDto;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.CourseReviewRepository;
import com.learnhub.repository.EnrollmentRepository;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Entity to DTO conversion. Must be called inside a transaction: it walks lazy associations.
 */
@Component
public class CourseMapper {

    private final EnrollmentRepository enrollments;
    private final CourseReviewRepository reviews;
    private final CourseRepository courses;

    public CourseMapper(EnrollmentRepository enrollments, CourseReviewRepository reviews, CourseRepository courses) {
        this.enrollments = enrollments;
        this.reviews = reviews;
        this.courses = courses;
    }

    public CourseSummaryDto summary(Course course) {
        int lessonCount = 0;
        int totalSeconds = 0;
        for (CourseModule module : course.getModules()) {
            for (Lesson lesson : module.getLessons()) {
                lessonCount++;
                totalSeconds += Objects.requireNonNullElse(lesson.getDurationSeconds(), 0);
            }
        }
        String thumbnailUrl = course.getThumbnail() == null ? null : "/media/" + course.getThumbnail().getId() + "/content";
        RatingDto rating = course.getId() == null ? RatingDto.NONE : RatingDto.fromStats(reviews.stats(course.getId()));
        return new CourseSummaryDto(
                course.getId(),
                course.getTitle(),
                course.getSlug(),
                course.getShortDescription(),
                course.getLevel(),
                course.getStatus(),
                course.getLanguage(),
                course.getEstimatedDurationMinutes(),
                CategoryDto.from(course.getCategory()),
                TrainerDto.from(course.getTrainer()),
                thumbnailUrl,
                course.getModules().size(),
                lessonCount,
                totalSeconds,
                enrollments.countByCourseId(course.getId()),
                course.getPublishedAt(),
                course.getUpdatedAt(),
                rating.average(),
                rating.count(),
                course.isPaid() ? course.getPriceCents() : null);
    }

    public CourseDetailDto detail(Course course, boolean enrolled, boolean canEdit) {
        return detail(course, enrolled, canEdit, null);
    }

    public CourseDetailDto detail(Course course, boolean enrolled, boolean canEdit, CourseProgressDto progress) {
        return detail(course, enrolled, canEdit, progress, null);
    }

    /** @param offer price and access of the viewer, for the public course page (null in the editor) */
    public CourseDetailDto detail(Course course, boolean enrolled, boolean canEdit, CourseProgressDto progress,
                                  com.learnhub.dto.payment.CourseOfferDto offer) {
        var modules = course.getModules().stream().map(this::module).toList();
        Long thumbnailId = course.getThumbnail() == null ? null : course.getThumbnail().getId();
        Long trainerId = course.getTrainer().getId();
        var trainerStats = new CourseDetailDto.TrainerStats(
                courses.countByTrainerIdAndStatus(trainerId, CourseStatus.PUBLISHED),
                enrollments.countLearnersOfTrainer(trainerId));
        return new CourseDetailDto(summary(course), course.getDescription(), thumbnailId, modules, enrolled, canEdit, progress,
                CourseTexts.lines(course.getObjectives()), CourseTexts.skills(course.getSkills()), trainerStats, offer);
    }

    public ModuleDto module(CourseModule module) {
        var lessons = module.getLessons().stream()
                .map(l -> new LessonSummaryDto(l.getId(), l.getTitle(), l.getType(), l.getPosition(),
                        l.getDurationSeconds(), l.isPreview(), l.getMedia() != null))
                .toList();
        var quizzes = module.getQuizzes().stream()
                .map(q -> new QuizSummaryDto(q.getId(), q.getTitle(), q.getQuestions().size(), q.getPassingScore()))
                .toList();
        return new ModuleDto(module.getId(), module.getTitle(), module.getDescription(), module.getPosition(), lessons, quizzes);
    }

    public LessonDto lesson(Lesson lesson) {
        return lesson(lesson, null);
    }

    public LessonDto lesson(Lesson lesson, LessonProgressDto progress) {
        Course course = lesson.getModule().getCourse();
        return new LessonDto(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getType(),
                lesson.getContent(),
                lesson.getDurationSeconds(),
                lesson.isPreview(),
                lesson.getPosition(),
                lesson.getModule().getId(),
                course.getId(),
                course.getSlug(),
                lesson.getMedia() == null ? null : MediaFileDto.from(lesson.getMedia()),
                progress);
    }

    public EnrollmentDto enrollment(Enrollment enrollment, Long resumeLessonId) {
        return new EnrollmentDto(
                enrollment.getId(),
                summary(enrollment.getCourse()),
                enrollment.getStatus(),
                enrollment.getProgressPercent(),
                enrollment.getCreatedAt(),
                enrollment.getLastAccessedAt(),
                enrollment.getCompletedAt(),
                resumeLessonId);
    }
}
