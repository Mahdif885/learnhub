package com.learnhub.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.ai.ChatModelClient;
import com.learnhub.ai.QuizDraftParser;
import com.learnhub.config.AppProperties;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.QuestionType;
import com.learnhub.dto.quiz.GenerateQuestionsRequest;
import com.learnhub.dto.quiz.GeneratedQuestionsDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseModuleRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drafts quiz questions from a module's lessons with the same model as the AI tutor (local Ollama by default).
 *
 * <ul>
 *   <li>Only the course's trainer (or an admin) can ask, for their own module.</li>
 *   <li>The model sees the module's lesson texts and PDF contents, nothing else, and must answer in JSON.</li>
 *   <li>Answers are checked by {@link QuizDraftParser}: a question without exactly the right number of correct
 *       answers is dropped. Nothing is saved: the trainer reviews the drafts in the quiz editor.</li>
 *   <li>One generation at a time per trainer, 20 per hour.</li>
 * </ul>
 */
@Service
public class QuizGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(QuizGeneratorService.class);
    static final int MAX_PER_HOUR = 20;
    private static final int MAX_CONTEXT = 24_000;

    private final CourseModuleRepository modules;
    private final CourseAccess access;
    private final TutorContextBuilder contextBuilder;
    private final ChatModelClient model;
    private final AppProperties.Tutor config;
    private final ObjectMapper json;
    private final TransactionTemplate readOnly;
    private final Map<Long, Deque<Instant>> recent = new ConcurrentHashMap<>();
    private final Set<Long> running = ConcurrentHashMap.newKeySet();

    public QuizGeneratorService(CourseModuleRepository modules, CourseAccess access, TutorContextBuilder contextBuilder,
                                ChatModelClient model, AppProperties properties, ObjectMapper json,
                                PlatformTransactionManager transactionManager) {
        this.modules = modules;
        this.access = access;
        this.contextBuilder = contextBuilder;
        this.model = model;
        this.config = properties.tutor();
        this.json = json;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
    }

    public GeneratedQuestionsDto generate(Long moduleId, GenerateQuestionsRequest request, AppUserPrincipal user) {
        // Read the module in a short transaction: the model call can take a minute and holds no connection
        String content = readOnly.execute(tx -> moduleContent(moduleId, user));
        if (!config.enabled() || !model.available()) {
            throw new ApiException(Response.Status.SERVICE_UNAVAILABLE,
                    "Le modèle d'IA n'est pas disponible. Démarrez-le (docker compose --profile ai up -d) puis réessayez.");
        }
        if (!running.add(user.id())) {
            throw ApiException.conflict("Une génération est déjà en cours : attendez qu'elle se termine");
        }
        try {
            limitRate(user.id());
            Set<QuestionType> types = request.types() == null || request.types().isEmpty()
                    ? EnumSet.allOf(QuestionType.class) : EnumSet.copyOf(request.types());
            List<String> avoid = request.avoid() == null ? List.of() : request.avoid();
            StringBuilder answer = new StringBuilder();
            long started = System.currentTimeMillis();
            model.stream(new ChatModelClient.Request(instructions(request, types, avoid), content,
                    List.of(new ChatModelClient.Message("user", "Rédige maintenant les " + request.count() + " questions, en JSON.")),
                    Math.min(4000, 300 + 260 * request.count()), true), answer::append);
            QuizDraftParser.Result result = QuizDraftParser.parse(answer.toString(), json, avoid, types, request.count());
            log.info("Quiz drafts for module {}: {} kept, {} dropped, {} ms", moduleId, result.questions().size(),
                    result.rejected(), System.currentTimeMillis() - started);
            if (result.questions().isEmpty()) {
                throw new ApiException(Response.Status.BAD_GATEWAY,
                        "Le modèle n'a pas proposé de question exploitable. Réessayez, ou ajoutez du contenu aux leçons.");
            }
            return new GeneratedQuestionsDto(result.questions(), result.rejected(), config.model());
        } catch (ChatModelClient.ChatModelException e) {
            throw new ApiException(Response.Status.BAD_GATEWAY, e.getMessage());
        } finally {
            running.remove(user.id());
        }
    }

    /** The module's lessons as text, within the budget. */
    private String moduleContent(Long moduleId, AppUserPrincipal user) {
        CourseModule module = modules.findById(moduleId).orElseThrow(() -> ApiException.notFound("Module introuvable"));
        access.requireEdit(module.getCourse(), user);
        int budget = Math.min(MAX_CONTEXT, config.contextChars());
        StringBuilder out = new StringBuilder("<module titre=\"").append(module.getTitle().replace("\"", "'"))
                .append("\" cours=\"").append(module.getCourse().getTitle().replace("\"", "'")).append("\">\n");
        int textChars = 0;
        for (Lesson lesson : module.getLessons()) {
            String text = contextBuilder.lessonText(lesson).strip();
            if (text.isEmpty() || text.startsWith("(Vidéo sans transcription")) {
                continue;
            }
            String block = "<lecon titre=\"" + lesson.getTitle().replace("\"", "'") + "\">\n" + text + "\n</lecon>\n";
            if (out.length() + block.length() > budget) {
                block = block.substring(0, Math.max(0, budget - out.length() - 30)) + "\n[…]\n</lecon>\n";
            }
            out.append(block);
            textChars += text.length();
            if (out.length() >= budget) {
                break;
            }
        }
        if (textChars < 200) {
            throw ApiException.badRequest("Ce module n'a pas assez de contenu écrit : ajoutez le texte des leçons, "
                    + "un document PDF ou des notes aux vidéos, puis réessayez.");
        }
        return out.append("</module>").toString();
    }

    static String instructions(GenerateQuestionsRequest request, Set<QuestionType> types, List<String> avoid) {
        StringBuilder s = new StringBuilder("""
                Tu es concepteur pédagogique. Tu rédiges des questions de quiz en français pour vérifier qu'un apprenant \
                a compris le module ci-dessous.

                Règles :
                - Appuie-toi UNIQUEMENT sur le contenu du module : chaque bonne réponse doit s'y trouver.
                - Teste la compréhension et l'application, pas des détails de mise en forme ni des titres.
                - Une question = une idée, formulée clairement, sans double négation.
                - Les mauvaises réponses sont plausibles pour quelqu'un qui n'a pas compris, jamais absurdes.
                - Pas de « toutes les réponses ci-dessus » ni de « aucune de ces réponses ».
                - Ajoute une explication courte (1 à 2 phrases) qui dit pourquoi la bonne réponse est juste.
                """);
        s.append("- Types autorisés : ");
        List<String> allowed = types.stream().map(t -> switch (t) {
            case SINGLE_CHOICE -> "SINGLE_CHOICE (4 réponses, exactement 1 correcte)";
            case MULTIPLE_CHOICE -> "MULTIPLE_CHOICE (4 réponses, 2 ou 3 correctes)";
            case TRUE_FALSE -> "TRUE_FALSE (réponses « Vrai » et « Faux », 1 correcte)";
        }).toList();
        s.append(String.join(" ; ", allowed)).append(". Varie les types si plusieurs sont autorisés.\n");
        if (request.focus() != null && !request.focus().isBlank()) {
            s.append("- Consigne du formateur : ").append(request.focus().strip()).append('\n');
        }
        if (!avoid.isEmpty()) {
            s.append("- Le quiz contient déjà ces questions, n'en propose pas de semblables :\n");
            avoid.stream().limit(30).forEach(q -> s.append("  * ").append(q.replace('\n', ' ')).append('\n'));
        }
        s.append("""

                Réponds uniquement avec un objet JSON, sans texte autour, de cette forme :
                {"questions": [{"text": "…", "type": "SINGLE_CHOICE", "choices": [{"text": "…", "correct": true}, \
                {"text": "…", "correct": false}], "explanation": "…"}]}
                """);
        s.append("Nombre de questions : ").append(request.count()).append('.');
        return s.toString();
    }

    private void limitRate(Long userId) {
        Instant now = Instant.now();
        Deque<Instant> times = recent.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minusSeconds(3600))) {
                times.pollFirst();
            }
            if (times.size() >= MAX_PER_HOUR) {
                throw new ApiException(Response.Status.TOO_MANY_REQUESTS, "Limite de " + MAX_PER_HOUR + " générations par heure atteinte");
            }
            times.addLast(now);
        }
    }
}
