package com.learnhub.service;

import com.learnhub.domain.AttemptAnswer;
import com.learnhub.domain.AttemptStatus;
import com.learnhub.domain.Choice;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Question;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.QuizAttempt;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.quiz.AnswerRequest;
import com.learnhub.dto.quiz.AttemptDto;
import com.learnhub.dto.quiz.AttemptResultDto;
import com.learnhub.dto.quiz.AttemptStateDto;
import com.learnhub.dto.quiz.AttemptSummaryDto;
import com.learnhub.dto.quiz.QuizInfoDto;
import com.learnhub.dto.quiz.SubmitRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.repository.QuizRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Taking a quiz: rules, starting an attempt, instant grading.
 *
 * <ul>
 *   <li>Only learners enrolled in the (published) course can take its quizzes.</li>
 *   <li>An attempt started and not submitted can be resumed; starting again returns it.</li>
 *   <li>With a time limit, answers are accepted until the deadline plus {@link #GRACE}
 *       (network delays); after that the attempt expires with a score of 0.</li>
 *   <li>Every attempt counts towards the limit, including expired ones.</li>
 * </ul>
 */
@Service
@Transactional
public class QuizTakingService {

    /** Tolerance after the deadline for an answer sheet already on its way. */
    static final Duration GRACE = Duration.ofSeconds(30);

    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final UserRepository users;
    private final CourseAccess access;
    private final QuizViews views;
    private final RealtimeNotifier notifier;
    private final ProgressService progress;

    public QuizTakingService(QuizRepository quizzes, QuizAttemptRepository attempts, UserRepository users,
                             CourseAccess access, QuizViews views, RealtimeNotifier notifier, ProgressService progress) {
        this.quizzes = quizzes;
        this.attempts = attempts;
        this.users = users;
        this.access = access;
        this.views = views;
        this.notifier = notifier;
        this.progress = progress;
    }

    public QuizInfoDto info(Long quizId, AppUserPrincipal user) {
        Quiz quiz = visibleQuiz(quizId, user);
        Course course = quiz.getModule().getCourse();
        boolean enrolled = isLearnerOf(course, user);

        List<QuizAttempt> mine = enrolled ? history(quiz, user) : List.of();
        QuizAttempt inProgress = mine.stream().filter(a -> a.getStatus() == AttemptStatus.IN_PROGRESS).findFirst().orElse(null);
        int used = mine.size();
        Integer left = quiz.getMaxAttempts() == null ? null : Math.max(0, quiz.getMaxAttempts() - used);

        String blocked = null;
        if (!enrolled) {
            blocked = access.canEdit(course, user)
                    ? "Vous êtes le formateur de ce cours : seuls les apprenants inscrits passent le quiz."
                    : "Inscrivez-vous au cours pour passer ce quiz.";
        } else if (inProgress == null && left != null && left == 0) {
            blocked = "Vous avez utilisé toutes vos tentatives.";
        }

        Double best = mine.stream().map(QuizAttempt::getPercentage).filter(Objects::nonNull).max(Double::compare).orElse(null);
        boolean passed = mine.stream().anyMatch(a -> Boolean.TRUE.equals(a.getPassed()));
        List<AttemptSummaryDto> summaries = mine.stream().map(views::summary).toList();

        return new QuizInfoDto(quiz.getId(), quiz.getTitle(), quiz.getDescription(), course.getId(), course.getSlug(),
                course.getTitle(), quiz.getModule().getTitle(), quiz.getQuestions().size(), totalPoints(quiz),
                quiz.getTimeLimitSeconds(), quiz.getMaxAttempts(), quiz.getPassingScore(), used, left, best, passed,
                inProgress == null ? null : inProgress.getId(), blocked == null, blocked, summaries);
    }

    /** Starts an attempt, or returns the one already in progress. */
    public AttemptDto start(Long quizId, AppUserPrincipal user) {
        Quiz quiz = visibleQuiz(quizId, user);
        if (!isLearnerOf(quiz.getModule().getCourse(), user)) {
            throw ApiException.forbidden("Inscrivez-vous au cours pour passer ce quiz");
        }
        List<QuizAttempt> mine = history(quiz, user); // also expires stale attempts
        var running = mine.stream().filter(a -> a.getStatus() == AttemptStatus.IN_PROGRESS).findFirst();
        if (running.isPresent()) {
            return views.inProgress(running.get());
        }
        if (quiz.getMaxAttempts() != null && mine.size() >= quiz.getMaxAttempts()) {
            throw ApiException.conflict("Vous avez utilisé vos " + quiz.getMaxAttempts() + " tentatives pour ce quiz");
        }
        if (quiz.getQuestions().isEmpty()) {
            throw ApiException.badRequest("Ce quiz ne contient encore aucune question");
        }

        QuizAttempt attempt = new QuizAttempt(quiz, users.getReferenceById(user.id()), mine.size() + 1);
        if (quiz.isShuffleQuestions()) {
            List<Long> ids = new ArrayList<>(quiz.getQuestions().stream().map(Question::getId).toList());
            Collections.shuffle(ids);
            attempt.setQuestionOrder(ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        attempts.save(attempt);
        return views.inProgress(attempt);
    }

    /** Reads an attempt: the questions while it is running, the graded result afterwards. */
    public AttemptStateDto get(Long attemptId, AppUserPrincipal user) {
        QuizAttempt attempt = ownAttempt(attemptId, user);
        if (expireIfLate(attempt, Instant.now())) {
            notifyGraded(attempt);
        }
        return attempt.getStatus() == AttemptStatus.IN_PROGRESS
                ? AttemptStateDto.running(views.inProgress(attempt))
                : AttemptStateDto.finished(views.result(attempt));
    }

    public AttemptResultDto submit(Long attemptId, SubmitRequest request, AppUserPrincipal user) {
        QuizAttempt attempt = ownAttempt(attemptId, user);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw ApiException.conflict("Cette tentative est déjà terminée");
        }
        Instant now = Instant.now();
        if (expireIfLate(attempt, now)) {
            notifyGraded(attempt);
            return views.result(attempt);
        }

        Map<Long, Set<Long>> selections = new HashMap<>();
        for (AnswerRequest answer : request.answers()) {
            selections.put(answer.questionId(), new HashSet<>(answer.choiceIds()));
        }

        double score = 0;
        double max = 0;
        for (Question question : attempt.getQuiz().getQuestions()) {
            Set<Long> selected = selections.getOrDefault(question.getId(), Set.of());
            AttemptAnswer answer = new AttemptAnswer(question);
            for (Choice choice : question.getChoices()) {
                if (selected.contains(choice.getId())) {
                    answer.getSelectedChoices().add(choice);
                }
            }
            answer.setCorrect(QuizGrader.isCorrect(question, selected));
            answer.setEarnedPoints(QuizGrader.earnedPoints(question, selected));
            attempt.addAnswer(answer);
            score += answer.getEarnedPoints();
            max += question.getPoints();
        }
        finish(attempt, AttemptStatus.SUBMITTED, now, score, max);
        progress.onQuizGraded(attempt);
        notifyGraded(attempt);
        return views.result(attempt);
    }

    // ---------------------------------------------------------------- helpers

    /** The quiz, when its course page is visible to the user (404 otherwise). */
    private Quiz visibleQuiz(Long quizId, AppUserPrincipal user) {
        return quizzes.findById(quizId)
                .filter(q -> access.canView(q.getModule().getCourse(), user))
                .orElseThrow(() -> ApiException.notFound("Quiz introuvable"));
    }

    private boolean isLearnerOf(Course course, AppUserPrincipal user) {
        return course.getStatus() == CourseStatus.PUBLISHED && access.isEnrolled(course, user) && access.canLearn(course, user);
    }

    /** Attempts of the user, newest first, after expiring the ones past their deadline. */
    private List<QuizAttempt> history(Quiz quiz, AppUserPrincipal user) {
        List<QuizAttempt> mine = attempts.findByUserIdAndQuizIdOrderByAttemptNumberDesc(user.id(), quiz.getId());
        Instant now = Instant.now();
        mine.forEach(a -> expireIfLate(a, now));
        return mine;
    }

    /** Another learner's attempt answers 404, not 403, so attempt ids cannot be probed. */
    private QuizAttempt ownAttempt(Long attemptId, AppUserPrincipal user) {
        return attempts.findById(attemptId)
                .filter(a -> a.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Tentative introuvable"));
    }

    /** @return true when the attempt was running and is now expired */
    private boolean expireIfLate(QuizAttempt attempt, Instant now) {
        Instant deadline = QuizViews.deadline(attempt);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS || deadline == null || !now.isAfter(deadline.plus(GRACE))) {
            return false;
        }
        finish(attempt, AttemptStatus.EXPIRED, deadline, 0, totalPoints(attempt.getQuiz()));
        return true;
    }

    private static void finish(QuizAttempt attempt, AttemptStatus status, Instant at, double score, double max) {
        double percentage = QuizGrader.percentage(score, max);
        attempt.setStatus(status);
        attempt.setSubmittedAt(at);
        attempt.setScore(score);
        attempt.setMaxScore(max);
        attempt.setPercentage(percentage);
        attempt.setPassed(percentage >= attempt.getQuiz().getPassingScore());
    }

    private static double totalPoints(Quiz quiz) {
        return quiz.getQuestions().stream().mapToDouble(Question::getPoints).sum();
    }

    /** Tells the learner their score, and the trainer's live dashboard that a quiz was taken. */
    private void notifyGraded(QuizAttempt attempt) {
        Quiz quiz = attempt.getQuiz();
        Course course = quiz.getModule().getCourse();
        String learnerEmail = attempt.getUser().getEmail();
        String learnerName = attempt.getUser().getFullName();
        String trainerEmail = course.getTrainer().getEmail();
        long percent = Math.round(attempt.getPercentage());
        boolean passed = Boolean.TRUE.equals(attempt.getPassed());
        Map<String, Object> data = Map.of("courseId", course.getId(), "quizId", quiz.getId(),
                "attemptId", attempt.getId(), "percentage", attempt.getPercentage(), "passed", passed);

        var toLearner = NotificationMessage.of("QUIZ_GRADED", passed ? "Quiz réussi" : "Quiz corrigé",
                "Vous avez obtenu " + percent + " % à « " + quiz.getTitle() + " »", data);
        var toTrainer = NotificationMessage.of("QUIZ_SUBMITTED", passed ? "Quiz réussi" : "Quiz échoué",
                learnerName + " a obtenu " + percent + " % à « " + quiz.getTitle() + " »", data);
        AfterCommit.run(() -> {
            notifier.notifyUser(learnerEmail, toLearner);
            notifier.notifyUser(trainerEmail, toTrainer);
            notifier.publishCourseActivity(course.getId(), toTrainer);
        });
    }
}
