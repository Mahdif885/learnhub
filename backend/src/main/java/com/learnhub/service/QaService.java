package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonAnswer;
import com.learnhub.domain.LessonQuestion;
import com.learnhub.domain.QuestionVote;
import com.learnhub.domain.Role;
import com.learnhub.domain.User;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.qa.AnswerDto;
import com.learnhub.dto.qa.AnswerRequest;
import com.learnhub.dto.qa.AuthorDto;
import com.learnhub.dto.qa.InboxItemDto;
import com.learnhub.dto.qa.QaEvent;
import com.learnhub.dto.qa.QuestionDto;
import com.learnhub.dto.qa.QuestionListDto;
import com.learnhub.dto.qa.QuestionRequest;
import com.learnhub.dto.qa.VoteDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.LessonAnswerRepository;
import com.learnhub.repository.LessonQuestionRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.QuestionVoteRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Questions and answers under each lesson.
 *
 * <ul>
 *   <li>Read: whoever may open the lesson. Ask, answer, vote: enrolled learners with access, and course editors.</li>
 *   <li>The question's author or a course editor marks the answer that solved it.</li>
 *   <li>Authors delete their own posts; the course trainer and administrators delete anything (moderation).</li>
 *   <li>The trainer is notified of new questions, the author of new answers. Everyone on the lesson page is told
 *       live through {@code /topic/lessons/{id}/questions}; the event carries no content, clients reload through
 *       the API so the access rules always apply.</li>
 * </ul>
 */
@Service
@Transactional
public class QaService {

    public static final String TOPIC = "/topic/lessons/%d/questions";
    static final int MAX_POSTS_PER_HOUR = 30;

    private final LessonQuestionRepository questions;
    private final LessonAnswerRepository answers;
    private final QuestionVoteRepository votes;
    private final LessonRepository lessons;
    private final UserRepository users;
    private final CourseAccess access;
    private final RealtimeNotifier notifier;
    private final SimpMessagingTemplate messaging;

    public QaService(LessonQuestionRepository questions, LessonAnswerRepository answers, QuestionVoteRepository votes,
                     LessonRepository lessons, UserRepository users, CourseAccess access, RealtimeNotifier notifier,
                     SimpMessagingTemplate messaging) {
        this.questions = questions;
        this.answers = answers;
        this.votes = votes;
        this.lessons = lessons;
        this.users = users;
        this.access = access;
        this.notifier = notifier;
        this.messaging = messaging;
    }

    // ------------------------------------------------------------------ reading

    /** @param sort {@code recent} (default) or {@code votes} */
    @Transactional(readOnly = true)
    public QuestionListDto list(Long lessonId, String sort, AppUserPrincipal user) {
        Lesson lesson = readableLesson(lessonId, user);
        Course course = lesson.getModule().getCourse();
        List<QuestionDto> items = toDtos(questions.forLesson(lessonId), course, user);
        if ("votes".equals(sort)) {
            items = items.stream()
                    .sorted(Comparator.comparingLong(QuestionDto::votes).reversed()
                            .thenComparing(QuestionDto::createdAt, Comparator.reverseOrder()))
                    .toList();
        }
        return new QuestionListDto(items, access.canLearn(course, user), access.canEdit(course, user));
    }

    /** Questions of the trainer's courses (all courses for an admin), newest first. */
    @Transactional(readOnly = true)
    public List<InboxItemDto> inbox(boolean unansweredOnly, AppUserPrincipal user) {
        List<LessonQuestion> found = user.role() == Role.ADMIN
                ? questions.inboxAll(PageRequest.of(0, 200))
                : questions.inbox(user.id(), PageRequest.of(0, 200));
        Map<Long, List<LessonAnswer>> byQuestion = answersByQuestion(found);
        return found.stream()
                .map(q -> {
                    List<LessonAnswer> replies = byQuestion.getOrDefault(q.getId(), List.of());
                    boolean answered = q.getAcceptedAnswerId() != null
                            || replies.stream().anyMatch(a -> isStaff(a.getAuthor(), q.getCourse()));
                    return new InboxItemDto(q.getId(), q.getTitle(), q.getBody(), AuthorDto.of(q.getAuthor(), q.getCourse()).name(),
                            q.getCreatedAt(), q.getCourse().getId(), q.getCourse().getTitle(), q.getCourse().getSlug(),
                            q.getLesson().getId(), q.getLesson().getTitle(), replies.size(), answered);
                })
                .filter(item -> !unansweredOnly || !item.answered())
                .limit(100)
                .toList();
    }

    /** STOMP subscription check for {@code /topic/lessons/{id}/questions}. */
    @Transactional(readOnly = true)
    public boolean canWatch(Long lessonId, AppUserPrincipal user) {
        return lessons.findById(lessonId).map(l -> access.canOpenLesson(l, user)).orElse(false);
    }

    // ------------------------------------------------------------------ writing

    public QuestionDto ask(Long lessonId, QuestionRequest request, AppUserPrincipal user) {
        Lesson lesson = readableLesson(lessonId, user);
        Course course = lesson.getModule().getCourse();
        requireParticipant(course, user);
        limitRate(user);

        LessonQuestion question = new LessonQuestion();
        question.setLesson(lesson);
        question.setCourse(course);
        question.setAuthor(users.getReferenceById(user.id()));
        question.setTitle(request.title().strip());
        question.setBody(request.body().strip());
        questions.save(question);

        if (!course.getTrainer().getId().equals(user.id())) {
            String trainerEmail = course.getTrainer().getEmail();
            String author = AuthorDto.of(question.getAuthor(), course).name();
            var message = NotificationMessage.of("QUESTION_ASKED", "Nouvelle question",
                    author + " demande : « " + question.getTitle() + " » (" + lesson.getTitle() + ")",
                    link(course, lesson, question));
            Long courseId = course.getId();
            AfterCommit.run(() -> {
                notifier.notifyUser(trainerEmail, message);
                notifier.publishCourseActivity(courseId, message);
            });
        }
        publish("QUESTION_CREATED", lessonId, question.getId());
        return toDtos(List.of(question), course, user).get(0);
    }

    public AnswerDto answer(Long questionId, AnswerRequest request, AppUserPrincipal user) {
        LessonQuestion question = readableQuestion(questionId, user);
        Course course = question.getCourse();
        requireParticipant(course, user);
        limitRate(user);

        LessonAnswer answer = new LessonAnswer();
        answer.setQuestion(question);
        answer.setAuthor(users.getReferenceById(user.id()));
        answer.setBody(request.body().strip());
        question.getAnswers().add(answer);
        answers.save(answer);

        User asker = question.getAuthor();
        if (!asker.getId().equals(user.id())) {
            boolean fromTrainer = isStaff(answer.getAuthor(), course);
            String askerEmail = asker.getEmail();
            var message = NotificationMessage.of("QUESTION_ANSWERED",
                    fromTrainer ? "Le formateur vous a répondu" : "Nouvelle réponse",
                    AuthorDto.of(answer.getAuthor(), course).name() + " a répondu à « " + question.getTitle() + " »",
                    link(course, question.getLesson(), question));
            AfterCommit.run(() -> notifier.notifyUser(askerEmail, message));
        }
        publish("ANSWER_CREATED", question.getLesson().getId(), questionId);
        return toAnswer(answer, question, course, user);
    }

    public VoteDto vote(Long questionId, AppUserPrincipal user) {
        LessonQuestion question = readableQuestion(questionId, user);
        requireParticipant(question.getCourse(), user);
        if (question.getAuthor().getId().equals(user.id())) {
            throw ApiException.badRequest("Vous ne pouvez pas voter pour votre propre question");
        }
        var existing = votes.findByQuestionIdAndUserId(questionId, user.id());
        boolean voted;
        if (existing.isPresent()) {
            votes.delete(existing.get());
            voted = false;
        } else {
            votes.save(new QuestionVote(question, users.getReferenceById(user.id())));
            voted = true;
        }
        votes.flush();
        publish("VOTED", question.getLesson().getId(), questionId);
        return new VoteDto(votes.countByQuestionId(questionId), voted);
    }

    /** Marks an answer as the solution, or removes the mark when it is already the solution. */
    public QuestionDto accept(Long questionId, Long answerId, AppUserPrincipal user) {
        LessonQuestion question = readableQuestion(questionId, user);
        if (!canAccept(question, user)) {
            throw ApiException.forbidden("Seul l'auteur de la question ou le formateur peut choisir la solution");
        }
        LessonAnswer answer = answerOf(question, answerId);
        question.setAcceptedAnswerId(answer.getId().equals(question.getAcceptedAnswerId()) ? null : answer.getId());
        publish("ACCEPTED", question.getLesson().getId(), questionId);
        return toDtos(List.of(question), question.getCourse(), user).get(0);
    }

    public void deleteQuestion(Long questionId, AppUserPrincipal user) {
        LessonQuestion question = readableQuestion(questionId, user);
        if (!question.getAuthor().getId().equals(user.id()) && !access.canEdit(question.getCourse(), user)) {
            throw ApiException.forbidden("Vous ne pouvez supprimer que vos propres questions");
        }
        Long lessonId = question.getLesson().getId();
        questions.delete(question);
        publish("QUESTION_DELETED", lessonId, questionId);
    }

    public void deleteAnswer(Long questionId, Long answerId, AppUserPrincipal user) {
        LessonQuestion question = readableQuestion(questionId, user);
        LessonAnswer answer = answerOf(question, answerId);
        if (!answer.getAuthor().getId().equals(user.id()) && !access.canEdit(question.getCourse(), user)) {
            throw ApiException.forbidden("Vous ne pouvez supprimer que vos propres réponses");
        }
        if (answer.getId().equals(question.getAcceptedAnswerId())) {
            question.setAcceptedAnswerId(null);
        }
        question.getAnswers().remove(answer);
        publish("ANSWER_DELETED", question.getLesson().getId(), questionId);
    }

    // ------------------------------------------------------------------ rules

    private Lesson readableLesson(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        if (!access.canView(lesson.getModule().getCourse(), user)) {
            throw ApiException.notFound("Leçon introuvable");
        }
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Cette leçon est réservée aux inscrits");
        }
        return lesson;
    }

    private LessonQuestion readableQuestion(Long questionId, AppUserPrincipal user) {
        LessonQuestion question = questions.findById(questionId).orElseThrow(() -> ApiException.notFound("Question introuvable"));
        readableLesson(question.getLesson().getId(), user);
        return question;
    }

    private void requireParticipant(Course course, AppUserPrincipal user) {
        if (!access.canLearn(course, user)) {
            throw ApiException.forbidden("Inscrivez-vous au cours pour participer aux questions-réponses");
        }
    }

    private void limitRate(AppUserPrincipal user) {
        Instant since = Instant.now().minus(Duration.ofHours(1));
        long posts = questions.countByAuthorIdAndCreatedAtAfter(user.id(), since)
                + answers.countByAuthorIdAndCreatedAtAfter(user.id(), since);
        if (posts >= MAX_POSTS_PER_HOUR) {
            throw new ApiException(Response.Status.TOO_MANY_REQUESTS, "Vous avez beaucoup publié cette heure-ci : réessayez un peu plus tard");
        }
    }

    private boolean canAccept(LessonQuestion question, AppUserPrincipal user) {
        return user != null && (question.getAuthor().getId().equals(user.id()) || access.canEdit(question.getCourse(), user));
    }

    private static boolean isStaff(User author, Course course) {
        return author.getRole() == Role.ADMIN || course.getTrainer().getId().equals(author.getId());
    }

    private static LessonAnswer answerOf(LessonQuestion question, Long answerId) {
        return question.getAnswers().stream().filter(a -> a.getId().equals(answerId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Réponse introuvable"));
    }

    private void publish(String type, Long lessonId, Long questionId) {
        QaEvent event = new QaEvent(type, lessonId, questionId);
        AfterCommit.run(() -> messaging.convertAndSend(TOPIC.formatted(lessonId), event));
    }

    private static Map<String, Object> link(Course course, Lesson lesson, LessonQuestion question) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("courseId", course.getId());
        data.put("courseSlug", course.getSlug());
        data.put("lessonId", lesson.getId());
        data.put("questionId", question.getId());
        return data;
    }

    // ------------------------------------------------------------------ mapping

    private Map<Long, List<LessonAnswer>> answersByQuestion(List<LessonQuestion> found) {
        if (found.isEmpty()) {
            return Map.of();
        }
        return answers.forQuestions(found.stream().map(LessonQuestion::getId).toList()).stream()
                .collect(Collectors.groupingBy(a -> a.getQuestion().getId(), LinkedHashMap::new, Collectors.toList()));
    }

    private List<QuestionDto> toDtos(List<LessonQuestion> found, Course course, AppUserPrincipal user) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Long> ids = found.stream().map(LessonQuestion::getId).toList();
        Map<Long, List<LessonAnswer>> byQuestion = answersByQuestion(found);
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : votes.counts(ids)) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        Set<Long> votedByMe = user == null ? new HashSet<>() : new HashSet<>(votes.votedBy(user.id(), ids));
        boolean moderator = access.canEdit(course, user);
        return found.stream().map(q -> {
            List<LessonAnswer> replies = byQuestion.getOrDefault(q.getId(), List.of());
            boolean mine = user != null && q.getAuthor().getId().equals(user.id());
            return new QuestionDto(q.getId(), q.getLesson().getId(), q.getTitle(), q.getBody(), AuthorDto.of(q.getAuthor(), course),
                    q.getCreatedAt(), counts.getOrDefault(q.getId(), 0L), votedByMe.contains(q.getId()), mine,
                    mine || moderator, mine || moderator, q.getAcceptedAnswerId() != null,
                    replies.stream().anyMatch(a -> isStaff(a.getAuthor(), course)),
                    replies.stream().map(a -> toAnswer(a, q, course, user)).toList());
        }).toList();
    }

    private AnswerDto toAnswer(LessonAnswer a, LessonQuestion q, Course course, AppUserPrincipal user) {
        boolean mine = user != null && a.getAuthor().getId().equals(user.id());
        return new AnswerDto(a.getId(), a.getBody(), AuthorDto.of(a.getAuthor(), course), a.getCreatedAt(),
                Objects.equals(a.getId(), q.getAcceptedAnswerId()), mine, mine || access.canEdit(course, user));
    }
}
