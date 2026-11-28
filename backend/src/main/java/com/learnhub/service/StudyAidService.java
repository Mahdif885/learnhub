package com.learnhub.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.ai.ChatModelClient;
import com.learnhub.ai.StudyAidParser;
import com.learnhub.config.AppProperties;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonStudyAid;
import com.learnhub.dto.study.StudyAidDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.LessonStudyAidRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Summary, key points and flashcards of a lesson, written by the tutor's model from the lesson text alone.
 *
 * <ul>
 *   <li>Generated once per lesson and shared: the next learner gets it instantly, and the model is not called again
 *       until the lesson text changes (then it is marked stale and anyone may refresh it).</li>
 *   <li>Anyone who can open the lesson can read it or ask for it; one generation per lesson at a time,
 *       10 per user per hour.</li>
 *   <li>The model's answer is checked by {@link StudyAidParser}; nothing is saved if it is unusable.</li>
 * </ul>
 */
@Service
public class StudyAidService {

    private static final Logger log = LoggerFactory.getLogger(StudyAidService.class);
    static final int MAX_PER_HOUR = 10;
    private static final int MAX_CONTEXT = 16_000;
    private static final int MIN_TEXT = 300;
    private static final TypeReference<List<StudyAidDto.Flashcard>> CARDS = new TypeReference<>() {};

    private final LessonRepository lessons;
    private final LessonStudyAidRepository aids;
    private final CourseAccess access;
    private final TutorContextBuilder contextBuilder;
    private final ChatModelClient model;
    private final AppProperties.Tutor config;
    private final ObjectMapper json;
    private final TransactionTemplate tx;
    private final TransactionTemplate readOnly;
    private final Set<Long> running = ConcurrentHashMap.newKeySet();
    private final Map<Long, Deque<Instant>> recent = new ConcurrentHashMap<>();

    public StudyAidService(LessonRepository lessons, LessonStudyAidRepository aids, CourseAccess access,
                           TutorContextBuilder contextBuilder, ChatModelClient model, AppProperties properties,
                           ObjectMapper json, PlatformTransactionManager transactionManager) {
        this.lessons = lessons;
        this.aids = aids;
        this.access = access;
        this.contextBuilder = contextBuilder;
        this.model = model;
        this.config = properties.tutor();
        this.json = json;
        this.tx = new TransactionTemplate(transactionManager);
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
    }

    private record LessonText(String title, String text, String hash) {}

    public StudyAidDto get(Long lessonId, AppUserPrincipal user) {
        return readOnly.execute(status -> {
            LessonText lesson = lessonText(lessonId, user);
            return aids.findByLessonId(lessonId).map(aid -> toDto(aid, lesson.hash()))
                    .orElseGet(() -> StudyAidDto.none(lessonId, canGenerate(lesson)));
        });
    }

    /** Generates the material, or returns the existing one if it is still up to date. */
    public StudyAidDto generate(Long lessonId, AppUserPrincipal user) {
        LessonText lesson = readOnly.execute(status -> lessonText(lessonId, user));
        StudyAidDto existing = readOnly.execute(status ->
                aids.findByLessonId(lessonId).map(aid -> toDto(aid, lesson.hash())).orElse(null));
        if (existing != null && !existing.stale()) {
            return existing;
        }
        if (lesson.text().length() < MIN_TEXT) {
            throw ApiException.badRequest("Cette leçon n'a pas assez de texte pour en tirer un résumé.");
        }
        if (!config.enabled() || !model.available()) {
            throw new ApiException(Response.Status.SERVICE_UNAVAILABLE,
                    "Le modèle d'IA n'est pas disponible pour le moment. Réessayez plus tard.");
        }
        if (!running.add(lessonId)) {
            throw ApiException.conflict("Le résumé de cette leçon est déjà en cours de rédaction : patientez quelques secondes");
        }
        try {
            limitRate(user.id());
            StringBuilder answer = new StringBuilder();
            long started = System.currentTimeMillis();
            String context = "<lecon titre=\"" + lesson.title().replace("\"", "'") + "\">\n"
                    + clip(lesson.text(), Math.min(MAX_CONTEXT, config.contextChars())) + "\n</lecon>";
            model.stream(new ChatModelClient.Request(INSTRUCTIONS, context,
                    List.of(new ChatModelClient.Message("user", "Rédige maintenant le résumé, les points clés et les fiches, en JSON.")),
                    2_500, true), answer::append);
            StudyAidParser.Result result = StudyAidParser.parse(answer.toString(), json);
            log.info("Study aid for lesson {}: {} points, {} cards, {} ms", lessonId, result.keyPoints().size(),
                    result.flashcards().size(), System.currentTimeMillis() - started);
            if (!result.usable()) {
                throw new ApiException(Response.Status.BAD_GATEWAY, "Le modèle n'a pas produit de fiches exploitables. Réessayez.");
            }
            return tx.execute(status -> save(lessonId, lesson.hash(), result));
        } catch (ChatModelClient.ChatModelException e) {
            throw new ApiException(Response.Status.BAD_GATEWAY, e.getMessage());
        } finally {
            running.remove(lessonId);
        }
    }

    static final String INSTRUCTIONS = """
            Tu es un enseignant qui prépare des fiches de révision en français pour la leçon ci-dessous.

            Règles :
            - Appuie-toi UNIQUEMENT sur le contenu de la leçon ; n'ajoute aucun fait qui n'y figure pas.
            - Résumé : 3 à 5 phrases simples qui disent l'essentiel, sans répéter le titre.
            - Points clés : 3 à 6 phrases courtes, chacune une idée à retenir.
            - Fiches : 5 à 8 cartes question-réponse. La question tient sur une ligne ; la réponse en 1 ou 2 phrases.
              Varie : définitions, « pourquoi », « comment », différences entre deux notions, exemples.
            - Pas de questions sur la mise en forme, les titres ou la longueur de la leçon.

            Réponds uniquement avec un objet JSON, sans texte autour, de cette forme :
            {"summary": "…", "keyPoints": ["…", "…"], "flashcards": [{"question": "…", "answer": "…"}]}
            """;

    private LessonText lessonText(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Cette leçon est réservée aux inscrits");
        }
        String text = contextBuilder.lessonText(lesson).strip();
        if (text.startsWith("(Vidéo sans transcription")) {
            text = "";
        }
        return new LessonText(lesson.getTitle(), text, sha256(lesson.getTitle() + "\n" + text));
    }

    private boolean canGenerate(LessonText lesson) {
        return lesson.text().length() >= MIN_TEXT && config.enabled();
    }

    private StudyAidDto save(Long lessonId, String hash, StudyAidParser.Result result) {
        LessonStudyAid aid = aids.findByLessonId(lessonId).orElseGet(() -> {
            LessonStudyAid a = new LessonStudyAid();
            a.setLesson(lessons.getReferenceById(lessonId));
            return a;
        });
        aid.setSummary(result.summary());
        aid.setKeyPoints(String.join("\n", result.keyPoints()));
        try {
            aid.setFlashcards(json.writeValueAsString(result.flashcards()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        aid.setContentHash(hash);
        aid.setModel(config.model());
        aids.saveAndFlush(aid);
        return toDto(aid, hash);
    }

    private StudyAidDto toDto(LessonStudyAid aid, String currentHash) {
        List<StudyAidDto.Flashcard> cards;
        try {
            cards = json.readValue(aid.getFlashcards(), CARDS);
        } catch (JsonProcessingException e) {
            cards = List.of();
        }
        List<String> points = aid.getKeyPoints().isBlank() ? List.of()
                : Arrays.stream(aid.getKeyPoints().split("\n")).filter(p -> !p.isBlank()).toList();
        return new StudyAidDto(aid.getLesson().getId(), true, !aid.getContentHash().equals(currentHash), config.enabled(),
                aid.getSummary(), points, cards, aid.getModel(), aid.getUpdatedAt());
    }

    private void limitRate(Long userId) {
        Instant now = Instant.now();
        Deque<Instant> times = recent.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minusSeconds(3600))) {
                times.pollFirst();
            }
            if (times.size() >= MAX_PER_HOUR) {
                throw new ApiException(Response.Status.TOO_MANY_REQUESTS, "Limite de " + MAX_PER_HOUR + " résumés par heure atteinte");
            }
            times.addLast(now);
        }
    }

    private static String clip(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max) + "\n[…]";
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
