package com.learnhub.service;

import com.learnhub.domain.AttemptAnswer;
import com.learnhub.domain.AttemptStatus;
import com.learnhub.domain.Choice;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Question;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.QuizAttempt;
import com.learnhub.dto.quiz.ChoiceRequest;
import com.learnhub.dto.quiz.QuestionRequest;
import com.learnhub.dto.quiz.QuizEditorDto;
import com.learnhub.dto.quiz.QuizRequest;
import com.learnhub.dto.quiz.QuizResultsDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseModuleRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.repository.QuizRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Quiz creation and results for trainers.
 *
 * <p>The editor saves the whole quiz at once. Before any learner has taken it, questions can be
 * freely added, removed and changed. Once attempts exist, grading must stay consistent with past
 * results: wording, explanations and order can still be edited, but not the questions, choices,
 * types, points or correct answers.</p>
 */
@Service
@Transactional
public class QuizAuthoringService {

    private final QuizRepository quizzes;
    private final CourseModuleRepository modules;
    private final QuizAttemptRepository attempts;
    private final CourseAccess access;
    private final QuizViews views;

    public QuizAuthoringService(QuizRepository quizzes, CourseModuleRepository modules, QuizAttemptRepository attempts,
                                CourseAccess access, QuizViews views) {
        this.quizzes = quizzes;
        this.modules = modules;
        this.attempts = attempts;
        this.access = access;
        this.views = views;
    }

    public QuizEditorDto create(Long moduleId, QuizRequest request, AppUserPrincipal user) {
        CourseModule module = modules.findById(moduleId).orElseThrow(() -> ApiException.notFound("Module introuvable"));
        access.requireEdit(module.getCourse(), user);
        validate(request);

        Quiz quiz = new Quiz();
        applySettings(quiz, request);
        request.questions().forEach(q -> quiz.addQuestion(newQuestion(q)));
        module.addQuiz(quiz);
        quizzes.save(quiz);
        return editorView(quiz, false);
    }

    @Transactional(readOnly = true)
    public QuizEditorDto get(Long quizId, AppUserPrincipal user) {
        Quiz quiz = editableQuiz(quizId, user);
        return editorView(quiz, attempts.existsByQuizId(quizId));
    }

    public QuizEditorDto update(Long quizId, QuizRequest request, AppUserPrincipal user) {
        Quiz quiz = editableQuiz(quizId, user);
        validate(request);
        boolean locked = attempts.existsByQuizId(quizId);
        applySettings(quiz, request);
        if (locked) {
            editInPlace(quiz, request.questions());
        } else {
            quiz.getQuestions().clear(); // orphanRemoval deletes the previous questions and choices
            request.questions().forEach(q -> quiz.addQuestion(newQuestion(q)));
        }
        return editorView(quiz, locked);
    }

    public void delete(Long quizId, AppUserPrincipal user) {
        Quiz quiz = editableQuiz(quizId, user);
        if (attempts.existsByQuizId(quizId)) {
            throw ApiException.conflict("Des apprenants ont déjà passé ce quiz : il ne peut plus être supprimé");
        }
        quiz.getModule().getQuizzes().remove(quiz);
    }

    @Transactional(readOnly = true)
    public QuizResultsDto results(Long quizId, AppUserPrincipal user) {
        Quiz quiz = editableQuiz(quizId, user);
        List<QuizAttempt> graded = attempts.findByQuizIdOrderByStartedAtDesc(quizId).stream()
                .filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS)
                .toList();

        Double average = graded.isEmpty() ? null : round(graded.stream().mapToDouble(a -> nz(a.getPercentage())).average().orElse(0));
        Map<Long, Boolean> passedByLearner = new HashMap<>();
        graded.forEach(a -> passedByLearner.merge(a.getUser().getId(), Boolean.TRUE.equals(a.getPassed()), Boolean::logicalOr));
        long passedLearners = passedByLearner.values().stream().filter(Boolean::booleanValue).count();
        Double passRate = passedByLearner.isEmpty() ? null : round(100.0 * passedLearners / passedByLearner.size());

        // Question by question: answers chosen, discrimination, alerts
        var questionInfos = quiz.getQuestions().stream()
                .map(q -> new QuizQuestionAnalysis.QuestionInfo(q.getId(), q.getText(), q.getType(), q.getChoices().stream()
                        .map(c -> new QuizQuestionAnalysis.ChoiceInfo(c.getId(), c.getText(), c.isCorrect())).toList()))
                .toList();
        var attemptRows = graded.stream().map(attempt -> {
            Map<Long, QuizQuestionAnalysis.Answer> answers = new HashMap<>();
            for (AttemptAnswer answer : attempt.getAnswers()) {
                answers.put(answer.getQuestion().getId(), new QuizQuestionAnalysis.Answer(answer.isCorrect(),
                        answer.getSelectedChoices().stream().map(Choice::getId).collect(Collectors.toSet())));
            }
            return new QuizQuestionAnalysis.Attempt(nz(attempt.getPercentage()), answers);
        }).toList();
        var questionStats = QuizQuestionAnalysis.analyse(questionInfos, attemptRows);

        var rows = graded.stream()
                .map(a -> new QuizResultsDto.LearnerAttempt(a.getUser().getFullName(), a.getUser().getEmail(), views.summary(a)))
                .toList();
        Course course = quiz.getModule().getCourse();
        return new QuizResultsDto(quiz.getId(), quiz.getTitle(), course.getId(), course.getTitle(), quiz.getPassingScore(),
                graded.size(), passedByLearner.size(), average, passRate, QuizQuestionAnalysis.MIN_ATTEMPTS, questionStats, rows);
    }

    // ---------------------------------------------------------------- helpers

    private Quiz editableQuiz(Long quizId, AppUserPrincipal user) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> ApiException.notFound("Quiz introuvable"));
        access.requireEdit(quiz.getModule().getCourse(), user);
        return quiz;
    }

    private static void applySettings(Quiz quiz, QuizRequest request) {
        quiz.setTitle(request.title().trim());
        quiz.setDescription(blankToNull(request.description()));
        quiz.setTimeLimitSeconds(request.timeLimitSeconds());
        quiz.setMaxAttempts(request.maxAttempts());
        quiz.setPassingScore(request.passingScore());
        quiz.setShuffleQuestions(request.shuffleQuestions());
        quiz.setShowCorrection(request.showCorrection());
    }

    private static Question newQuestion(QuestionRequest request) {
        Question question = new Question(request.text().trim(), request.type(), request.points(), blankToNull(request.explanation()));
        request.choices().forEach(c -> question.addChoice(new Choice(c.text().trim(), c.correct())));
        return question;
    }

    /** Applies wording and order changes when attempts exist; anything affecting grading is refused. */
    private static void editInPlace(Quiz quiz, List<QuestionRequest> requested) {
        String locked = "Des apprenants ont déjà passé ce quiz : vous pouvez corriger le texte des questions, "
                + "mais pas ajouter, supprimer ou changer les réponses, les types ou les points";
        Map<Long, Question> existing = quiz.getQuestions().stream().collect(Collectors.toMap(Question::getId, Function.identity()));
        Set<Long> requestedIds = requested.stream().map(QuestionRequest::id).filter(Objects::nonNull).collect(Collectors.toSet());
        if (requested.size() != existing.size() || !requestedIds.equals(existing.keySet())) {
            throw ApiException.conflict(locked);
        }
        for (int i = 0; i < requested.size(); i++) {
            QuestionRequest r = requested.get(i);
            Question q = existing.get(r.id());
            if (q.getType() != r.type() || q.getPoints() != r.points() || q.getChoices().size() != r.choices().size()) {
                throw ApiException.conflict(locked);
            }
            Map<Long, Choice> choices = q.getChoices().stream().collect(Collectors.toMap(Choice::getId, Function.identity()));
            for (ChoiceRequest c : r.choices()) {
                Choice choice = c.id() == null ? null : choices.get(c.id());
                if (choice == null || choice.isCorrect() != c.correct()) {
                    throw ApiException.conflict(locked);
                }
                choice.setText(c.text().trim());
            }
            q.setText(r.text().trim());
            q.setExplanation(blankToNull(r.explanation()));
            q.setPosition(i);
        }
        quiz.getQuestions().sort((a, b) -> Integer.compare(a.getPosition(), b.getPosition()));
    }

    /** Rules that Bean Validation cannot express: number of correct answers per question type. */
    private static void validate(QuizRequest request) {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < request.questions().size(); i++) {
            QuestionRequest q = request.questions().get(i);
            long correct = q.choices().stream().filter(ChoiceRequest::correct).count();
            String prefix = "Question " + (i + 1) + " : ";
            switch (q.type()) {
                case SINGLE_CHOICE -> {
                    if (correct != 1) problems.add(prefix + "une seule bonne réponse attendue");
                }
                case MULTIPLE_CHOICE -> {
                    if (correct < 1) problems.add(prefix + "cochez au moins une bonne réponse");
                }
                case TRUE_FALSE -> {
                    if (q.choices().size() != 2 || correct != 1) problems.add(prefix + "deux réponses (Vrai / Faux), dont une bonne");
                }
            }
            Set<String> texts = new HashSet<>();
            for (ChoiceRequest c : q.choices()) {
                if (!texts.add(c.text().trim().toLowerCase())) {
                    problems.add(prefix + "deux réponses identiques");
                    break;
                }
            }
        }
        if (!problems.isEmpty()) {
            throw ApiException.badRequest(String.join(". ", problems));
        }
    }

    private QuizEditorDto editorView(Quiz quiz, boolean hasAttempts) {
        CourseModule module = quiz.getModule();
        Course course = module.getCourse();
        var questions = quiz.getQuestions().stream()
                .map(q -> new QuizEditorDto.Question(q.getId(), q.getText(), q.getType(), q.getPoints(), q.getExplanation(),
                        q.getChoices().stream().map(c -> new QuizEditorDto.Choice(c.getId(), c.getText(), c.isCorrect())).toList()))
                .toList();
        return new QuizEditorDto(quiz.getId(), module.getId(), module.getTitle(), course.getId(), course.getTitle(), course.getSlug(),
                quiz.getTitle(), quiz.getDescription(), quiz.getTimeLimitSeconds(), quiz.getMaxAttempts(), quiz.getPassingScore(),
                quiz.isShuffleQuestions(), quiz.isShowCorrection(), hasAttempts, questions);
    }

    private static double nz(Double value) {
        return value == null ? 0 : value;
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
