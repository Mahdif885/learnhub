package com.learnhub.service;

import com.learnhub.domain.CodeExercise;
import com.learnhub.domain.CodeSubmission;
import com.learnhub.domain.Lesson;
import com.learnhub.dto.course.ProgressUpdateRequest;
import com.learnhub.dto.exercise.ExerciseDtos.ExerciseDto;
import com.learnhub.dto.exercise.ExerciseDtos.ExerciseRequest;
import com.learnhub.dto.exercise.ExerciseDtos.LearnerExerciseDto;
import com.learnhub.dto.exercise.ExerciseDtos.SubmissionRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CodeExerciseRepository;
import com.learnhub.repository.CodeSubmissionRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * JavaScript exercises under lessons. The tests run in the learner's browser (a Web Worker with a time limit),
 * so the server trusts the browser's verdict: fine for practice, which is what this is; a graded exam would need
 * the code to run on the server. Passing marks the lesson completed for an enrolled learner.
 */
@Service
@Transactional
public class ExerciseService {

    private final CodeExerciseRepository exercises;
    private final CodeSubmissionRepository submissions;
    private final LessonRepository lessons;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final CourseAccess access;
    private final ProgressService progress;

    public ExerciseService(CodeExerciseRepository exercises, CodeSubmissionRepository submissions, LessonRepository lessons,
                           UserRepository users, EnrollmentRepository enrollments, CourseAccess access, ProgressService progress) {
        this.exercises = exercises;
        this.submissions = submissions;
        this.lessons = lessons;
        this.users = users;
        this.enrollments = enrollments;
        this.access = access;
        this.progress = progress;
    }

    // ---------------------------------------------------------------- learner

    @Transactional(readOnly = true)
    public LearnerExerciseDto forLearner(Long lessonId, AppUserPrincipal user) {
        openable(lessonId, user);
        return exercises.findByLessonId(lessonId).map(e -> {
            Optional<CodeSubmission> mine = submissions.findByUserIdAndLessonId(user.id(), lessonId);
            boolean passed = mine.map(CodeSubmission::isPassed).orElse(false);
            return new LearnerExerciseDto(lessonId, true, e.getInstructions(), e.getStarterCode(), e.getTests(),
                    mine.map(CodeSubmission::getCode).orElse(null), passed, passed ? e.getSolution() : null);
        }).orElse(LearnerExerciseDto.none(lessonId));
    }

    public LearnerExerciseDto submit(Long lessonId, SubmissionRequest request, AppUserPrincipal user) {
        Lesson lesson = openable(lessonId, user);
        if (exercises.findByLessonId(lessonId).isEmpty()) {
            throw ApiException.notFound("Cette leçon n'a pas d'exercice");
        }
        CodeSubmission submission = submissions.findByUserIdAndLessonId(user.id(), lessonId).orElseGet(() -> {
            CodeSubmission s = new CodeSubmission();
            s.setUser(users.getReferenceById(user.id()));
            s.setLesson(lesson);
            return s;
        });
        submission.setCode(request.code());
        boolean newlyPassed = request.passed() && !submission.isPassed();
        if (newlyPassed) {
            submission.setPassed(true); // once passed, stays passed: later experiments do not undo it
            submission.setPassedAt(Instant.now());
        }
        submissions.saveAndFlush(submission);
        if (newlyPassed && enrollments.existsByUserIdAndCourseId(user.id(), lesson.getModule().getCourse().getId())) {
            progress.update(lessonId, new ProgressUpdateRequest(null, null, true), user);
        }
        return forLearner(lessonId, user);
    }

    // ---------------------------------------------------------------- trainer

    @Transactional(readOnly = true)
    public ExerciseDto forTrainer(Long lessonId, AppUserPrincipal user) {
        editable(lessonId, user);
        return exercises.findByLessonId(lessonId).map(ExerciseService::toDto)
                .orElseThrow(() -> ApiException.notFound("Pas d'exercice pour cette leçon"));
    }

    public ExerciseDto save(Long lessonId, ExerciseRequest request, AppUserPrincipal user) {
        Lesson lesson = editable(lessonId, user);
        CodeExercise exercise = exercises.findByLessonId(lessonId).orElseGet(() -> {
            CodeExercise e = new CodeExercise();
            e.setLesson(lesson);
            return e;
        });
        exercise.setInstructions(request.instructions().strip());
        exercise.setStarterCode(request.starterCode());
        exercise.setTests(request.tests());
        exercise.setSolution(request.solution() == null || request.solution().isBlank() ? null : request.solution());
        return toDto(exercises.saveAndFlush(exercise));
    }

    public void delete(Long lessonId, AppUserPrincipal user) {
        editable(lessonId, user);
        exercises.findByLessonId(lessonId).ifPresent(exercises::delete);
    }

    private Lesson openable(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Cette leçon est réservée aux inscrits");
        }
        return lesson;
    }

    private Lesson editable(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        access.requireEdit(lesson.getModule().getCourse(), user);
        return lesson;
    }

    private static ExerciseDto toDto(CodeExercise e) {
        return new ExerciseDto(e.getLesson().getId(), e.getInstructions(), e.getStarterCode(), e.getTests(), e.getSolution());
    }
}
