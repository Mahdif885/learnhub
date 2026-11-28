package com.learnhub.live;

import com.learnhub.domain.Quiz;
import com.learnhub.exception.ApiException;
import com.learnhub.live.LiveDtos.AnswerRequest;
import com.learnhub.live.LiveDtos.ChoiceView;
import com.learnhub.live.LiveDtos.HostView;
import com.learnhub.live.LiveDtos.JoinResponse;
import com.learnhub.live.LiveDtos.ParticipantView;
import com.learnhub.live.LiveDtos.PlayerView;
import com.learnhub.live.LiveDtos.QuestionSummary;
import com.learnhub.live.LiveDtos.QuestionView;
import com.learnhub.repository.QuizRepository;
import com.learnhub.security.AppUserPrincipal;
import com.learnhub.service.CourseAccess;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live classroom quiz, as on a projector: the trainer starts a session from one of their quizzes, people join from
 * their phone with a 6-digit code and a nickname (no account), answer each question, and see the class's answers
 * once the trainer reveals them. No points, no ranking: only how the class answered, and whether you were right.
 *
 * <p>Sessions live in memory (they end with the class, or after {@link #IDLE} without activity). The trainer's screen
 * is told about each change on {@code /topic/live/{code}} (reserved to the trainer); phones refresh by polling.</p>
 */
@Service
public class LiveQuizService {

    static final Duration IDLE = Duration.ofHours(3);
    static final int MAX_PARTICIPANTS = 200;
    static final int MAX_SESSIONS_PER_HOST = 3;

    private final QuizRepository quizzes;
    private final CourseAccess access;
    private final SimpMessagingTemplate messaging;
    private final Map<String, LiveSession> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public LiveQuizService(QuizRepository quizzes, CourseAccess access, SimpMessagingTemplate messaging) {
        this.quizzes = quizzes;
        this.access = access;
        this.messaging = messaging;
    }

    // ---------------------------------------------------------------- trainer

    @Transactional(readOnly = true)
    public HostView start(Long quizId, AppUserPrincipal user) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> ApiException.notFound("Quiz introuvable"));
        access.requireEdit(quiz.getModule().getCourse(), user);
        List<LiveSession.Question> questions = quiz.getQuestions().stream()
                .filter(q -> !q.getChoices().isEmpty())
                .map(q -> new LiveSession.Question(q.getText(), q.getType().name(), q.getExplanation(),
                        q.getChoices().stream().map(c -> new LiveSession.Choice(c.getId(), c.getText(), c.isCorrect())).toList()))
                .toList();
        if (questions.isEmpty()) {
            throw ApiException.badRequest("Ce quiz n'a aucune question : ajoutez-en avant de le lancer en direct");
        }
        cleanUp();
        // A trainer keeps at most a few sessions open; the oldest is closed
        List<LiveSession> mine = sessions.values().stream().filter(s -> s.hostId == user.id())
                .sorted((a, b) -> a.touchedAt.compareTo(b.touchedAt)).toList();
        for (int i = 0; i <= mine.size() - MAX_SESSIONS_PER_HOST; i++) {
            sessions.remove(mine.get(i).code);
        }
        String code;
        do {
            code = String.format("%06d", random.nextInt(1_000_000));
        } while (sessions.containsKey(code));
        LiveSession session = new LiveSession(code, user.id(), quiz.getId(), quiz.getTitle(), questions);
        sessions.put(code, session);
        synchronized (session) {
            return hostView(session);
        }
    }

    public HostView host(String code, AppUserPrincipal user) {
        LiveSession session = hosted(code, user);
        synchronized (session) {
            return hostView(session);
        }
    }

    /** Opens the next question (the first one from the lobby), or ends after the last. */
    public HostView next(String code, AppUserPrincipal user) {
        LiveSession session = hosted(code, user);
        synchronized (session) {
            if (session.state == LiveSession.State.ENDED) {
                throw ApiException.conflict("La session est terminée");
            }
            if (session.index + 1 >= session.questions.size()) {
                session.state = LiveSession.State.ENDED;
            } else {
                session.index++;
                session.state = LiveSession.State.QUESTION;
            }
            return changed(session);
        }
    }

    /** Closes the current question and shows the class's answers and the right one. */
    public HostView reveal(String code, AppUserPrincipal user) {
        LiveSession session = hosted(code, user);
        synchronized (session) {
            if (session.state != LiveSession.State.QUESTION) {
                throw ApiException.conflict("Aucune question en cours");
            }
            session.state = LiveSession.State.REVEAL;
            return changed(session);
        }
    }

    public HostView end(String code, AppUserPrincipal user) {
        LiveSession session = hosted(code, user);
        synchronized (session) {
            session.state = LiveSession.State.ENDED;
            return changed(session);
        }
    }

    /** Removes someone (an unwelcome nickname); their answers go with them. */
    public HostView remove(String code, String participantId, AppUserPrincipal user) {
        LiveSession session = hosted(code, user);
        synchronized (session) {
            if (session.participants.remove(participantId) != null) {
                session.answers.forEach(a -> a.remove(participantId));
            }
            return changed(session);
        }
    }

    /** For the WebSocket interceptor: only the trainer who runs a session may follow its topic. */
    public boolean isHost(String code, long userId) {
        LiveSession session = sessions.get(code);
        return session != null && session.hostId == userId;
    }

    // ---------------------------------------------------------------- participants (public)

    public JoinResponse join(String code, String nickname) {
        LiveSession session = open(code);
        String clean = nickname == null ? "" : nickname.strip().replaceAll("\\s+", " ");
        if (clean.isEmpty()) {
            throw ApiException.badRequest("Choisissez un pseudo");
        }
        if (clean.length() > 20) {
            clean = clean.substring(0, 20).strip();
        }
        synchronized (session) {
            if (session.state == LiveSession.State.ENDED) {
                throw ApiException.conflict("Cette session est terminée");
            }
            if (session.participants.size() >= MAX_PARTICIPANTS) {
                throw ApiException.conflict("La session est complète");
            }
            String unique = clean;
            Set<String> taken = new HashSet<>();
            session.participants.values().forEach(n -> taken.add(n.toLowerCase()));
            for (int i = 2; taken.contains(unique.toLowerCase()); i++) {
                unique = clean + " " + i;
            }
            String id = UUID.randomUUID().toString();
            session.participants.put(id, unique);
            changed(session);
            return new JoinResponse(id, unique);
        }
    }

    public PlayerView player(String code, String participantId) {
        LiveSession session = open(code);
        synchronized (session) {
            return playerView(session, participantId);
        }
    }

    public PlayerView answer(String code, AnswerRequest request) {
        LiveSession session = open(code);
        synchronized (session) {
            if (!session.participants.containsKey(request.participantId())) {
                throw ApiException.forbidden("Rejoignez la session avant de répondre");
            }
            if (session.state != LiveSession.State.QUESTION || session.index != request.questionIndex()) {
                throw ApiException.conflict("Cette question est fermée");
            }
            LiveSession.Question question = session.current();
            Set<Long> valid = new HashSet<>();
            question.choices().forEach(c -> valid.add(c.id()));
            Set<Long> chosen = new LinkedHashSet<>(request.choiceIds());
            if (chosen.isEmpty() || !valid.containsAll(chosen)
                    || (!"MULTIPLE_CHOICE".equals(question.type()) && chosen.size() != 1)) {
                throw ApiException.badRequest("Réponse invalide");
            }
            session.answers.get(session.index).put(request.participantId(), chosen);
            changed(session);
            return playerView(session, request.participantId());
        }
    }

    // ---------------------------------------------------------------- views

    private HostView hostView(LiveSession s) {
        List<ParticipantView> people = s.participants.entrySet().stream()
                .map(e -> new ParticipantView(e.getKey(), e.getValue())).toList();
        QuestionView question = null;
        int answered = 0;
        if (s.current() != null && s.state != LiveSession.State.LOBBY && s.state != LiveSession.State.ENDED) {
            question = questionView(s, true, true);
            answered = s.answers.get(s.index).size();
        }
        List<QuestionSummary> summary = List.of();
        if (s.state == LiveSession.State.ENDED) {
            summary = new ArrayList<>();
            for (int i = 0; i <= Math.min(s.index, s.questions.size() - 1); i++) {
                summary.add(new QuestionSummary(i, s.questions.get(i).text(), s.answers.get(i).size(), s.correctCount(i)));
            }
        }
        return new HostView(s.code, s.quizId, s.quizTitle, s.state.name(), s.index, s.questions.size(), people, answered,
                question, summary, s.version);
    }

    private PlayerView playerView(LiveSession s, String participantId) {
        String nickname = participantId == null ? null : s.participants.get(participantId);
        boolean joined = nickname != null;
        QuestionView question = null;
        List<Long> mine = List.of();
        String result = null;
        if (joined && s.current() != null && (s.state == LiveSession.State.QUESTION || s.state == LiveSession.State.REVEAL)) {
            boolean revealed = s.state == LiveSession.State.REVEAL;
            question = questionView(s, revealed, revealed);
            Set<Long> chosen = s.answers.get(s.index).get(participantId);
            mine = chosen == null ? List.of() : List.copyOf(chosen);
            if (revealed) {
                result = chosen == null ? "NONE" : chosen.equals(s.current().correctIds()) ? "CORRECT" : "WRONG";
            }
        }
        return new PlayerView(s.code, s.quizTitle, s.state.name(), s.index, s.questions.size(), s.participants.size(),
                nickname, joined, question, mine, result, s.version);
    }

    private static QuestionView questionView(LiveSession s, boolean withCorrect, boolean withCounts) {
        LiveSession.Question q = s.current();
        Map<Long, Integer> counts = withCounts ? s.counts(s.index) : Map.of();
        List<ChoiceView> choices = q.choices().stream()
                .map(c -> new ChoiceView(c.id(), c.text(), withCorrect ? c.correct() : null, withCounts ? counts.get(c.id()) : null))
                .toList();
        boolean revealed = s.state == LiveSession.State.REVEAL;
        return new QuestionView(s.index, q.text(), q.type(), choices, revealed ? q.explanation() : null);
    }

    // ---------------------------------------------------------------- helpers

    private HostView changed(LiveSession session) {
        session.changed();
        messaging.convertAndSend("/topic/live/" + session.code, Map.of("code", session.code, "version", session.version));
        return hostView(session);
    }

    private LiveSession hosted(String code, AppUserPrincipal user) {
        LiveSession session = sessions.get(code);
        if (session == null || session.hostId != user.id()) {
            throw ApiException.notFound("Session introuvable ou terminée");
        }
        return session;
    }

    private LiveSession open(String code) {
        LiveSession session = code == null ? null : sessions.get(code.strip());
        if (session == null || session.touchedAt.isBefore(Instant.now().minus(IDLE))) {
            throw ApiException.notFound("Aucune session avec ce code. Vérifiez les 6 chiffres affichés au tableau.");
        }
        return session;
    }

    private void cleanUp() {
        Instant limit = Instant.now().minus(IDLE);
        sessions.values().removeIf(s -> s.touchedAt.isBefore(limit));
    }
}
