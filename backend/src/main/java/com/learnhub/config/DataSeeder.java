package com.learnhub.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.AppSetting;
import com.learnhub.domain.CodeExercise;
import com.learnhub.domain.Category;
import com.learnhub.domain.Choice;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseLevel;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonType;
import com.learnhub.domain.Question;
import com.learnhub.domain.QuestionType;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.Role;
import com.learnhub.domain.User;
import com.learnhub.repository.AppSettingRepository;
import com.learnhub.repository.CodeExerciseRepository;
import com.learnhub.repository.CategoryRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.MediaFileRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.service.CourseTexts;
import com.learnhub.service.MediaService;
import com.learnhub.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Demo data (app.seed.enabled=true).
 *
 * <ul>
 *   <li>On an empty database: the three demo accounts</li>
 *   <li>On every start, from {@code seed/demo-courses.json}: the demo courses that are missing (matched by slug),
 *       with their trainers and categories, and the demo lessons still holding an earlier version of their text.
 *       An existing database therefore receives new demo content without being reset.</li>
 * </ul>
 *
 * <pre>
 * admin@learnhub.local     / Admin123!     (ADMIN)
 * formateur@learnhub.local / Formateur123! (FORMATEUR)
 * apprenant@learnhub.local / Apprenant123! (APPRENANT)
 * leila.haddad@learnhub.local, karim.mansouri@learnhub.local / Formateur123! (FORMATEUR)
 * </pre>
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String CATALOG = "seed/demo-courses.json";
    private static final String PRICES_APPLIED = "demo.prices.applied";
    private static final String EXERCISE_APPLIED = "demo.exercise.applied";

    private final AppProperties properties;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final LessonRepository lessons;
    private final MediaFileRepository mediaFiles;
    private final MediaService media;
    private final StorageService storage;
    private final PasswordEncoder encoder;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;
    private final AppSettingRepository settings;
    private final CodeExerciseRepository exercises;

    public DataSeeder(AppProperties properties, UserRepository users, CategoryRepository categories,
                      CourseRepository courses, LessonRepository lessons, MediaFileRepository mediaFiles,
                      MediaService media, StorageService storage, PasswordEncoder encoder, ObjectMapper json,
                      PlatformTransactionManager transactionManager, AppSettingRepository settings,
                      CodeExerciseRepository exercises) {
        this.properties = properties;
        this.users = users;
        this.categories = categories;
        this.courses = courses;
        this.lessons = lessons;
        this.mediaFiles = mediaFiles;
        this.media = media;
        this.storage = storage;
        this.encoder = encoder;
        this.json = json;
        this.transaction = new TransactionTemplate(transactionManager);
        this.settings = settings;
        this.exercises = exercises;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.seed().enabled()) {
            return;
        }
        transaction.executeWithoutResult(status -> seedAccounts());
        try {
            seedCatalog();
            transaction.executeWithoutResult(status -> seedExercise());
        } catch (IOException | RuntimeException e) {
            // Demo content must never prevent the application from starting
            log.warn("Demo courses not inserted: {}", e.getMessage(), e);
        }
    }

    /** One JavaScript exercise under the "Les props" lesson of the React course, added once (a trainer may delete it). */
    private void seedExercise() {
        if (settings.existsById(EXERCISE_APPLIED)) {
            return;
        }
        courses.findBySlug("introduction-a-react").flatMap(course -> course.getModules().stream()
                .flatMap(m -> m.getLessons().stream()).filter(l -> l.getTitle().equals("Les props")).findFirst())
                .filter(lesson -> exercises.findByLessonId(lesson.getId()).isEmpty())
                .ifPresent(lesson -> {
                    CodeExercise exercise = new CodeExercise();
                    exercise.setLesson(lesson);
                    exercise.setInstructions("""
                            Écrivez la fonction `carte(props)` qui reçoit un objet `{ titre, duree }`, comme les props d'un composant, \
                            et renvoie le texte « titre : duree min ».

                            - Si `duree` est absente, utilisez 60 par défaut (valeur par défaut dans la déstructuration).
                            - Ne modifiez pas l'objet reçu : les props sont en lecture seule.""");
                    exercise.setStarterCode("""
                            function carte(props) {
                              // À vous de jouer
                            }
                            """);
                    exercise.setTests("""
                            test("affiche le titre et la durée", () => {
                              expect(carte({ titre: "Git", duree: 90 })).toBe("Git : 90 min");
                            });

                            test("utilise 60 minutes par défaut", () => {
                              expect(carte({ titre: "SQL" })).toBe("SQL : 60 min");
                            });

                            test("ne modifie pas les props", () => {
                              const props = Object.freeze({ titre: "React", duree: 45 });
                              expect(carte(props)).toBe("React : 45 min");
                            });
                            """);
                    exercise.setSolution("""
                            function carte({ titre, duree = 60 }) {
                              return `${titre} : ${duree} min`;
                            }
                            """);
                    exercises.save(exercise);
                    log.info("Demo exercise added to \"{}\"", lesson.getTitle());
                });
        settings.save(new AppSetting(EXERCISE_APPLIED, Instant.now().toString()));
    }

    // ------------------------------------------------------------------ accounts

    private void seedAccounts() {
        if (users.count() > 0) {
            return;
        }
        users.save(new User("admin@learnhub.local", encoder.encode("Admin123!"), "Admin", "LearnHub", Role.ADMIN));
        users.save(new User("formateur@learnhub.local", encoder.encode("Formateur123!"), "Sami", "Ben Ali", Role.FORMATEUR));
        users.save(new User("apprenant@learnhub.local", encoder.encode("Apprenant123!"), "Amira", "Trabelsi", Role.APPRENANT));

        log.info("Demo accounts inserted");
    }

    // ------------------------------------------------------------------ demo catalog (JSON)

    record Catalog(List<TrainerSeed> trainers, List<CategorySeed> categories, List<CourseSeed> courses) {}

    record TrainerSeed(String email, String password, String firstName, String lastName, String bio) {}

    record CategorySeed(String name, String slug) {}

    record CourseSeed(String slug, String title, String category, String trainer, String level, Integer estimatedMinutes,
                      String shortDescription, String description, List<String> objectives, List<String> skills,
                      Integer priceCents, List<ModuleSeed> modules) {}

    record ModuleSeed(String title, String description, List<LessonSeed> lessons, List<QuizSeed> quizzes) {}

    /** @param previousContents earlier versions of the demo text: a lesson still holding one is upgraded */
    record LessonSeed(String title, String type, Integer durationMinutes, String content, boolean preview, String file,
                      List<String> previousContents) {}

    record QuizSeed(String title, String description, int passingScore, Integer maxAttempts, Integer timeLimitMinutes,
                    List<QuestionSeed> questions) {}

    record QuestionSeed(String text, String type, double points, String explanation, List<ChoiceSeed> choices) {}

    record ChoiceSeed(String text, boolean correct) {}

    private void seedCatalog() throws IOException {
        Catalog catalog;
        try (InputStream in = new ClassPathResource(CATALOG).getInputStream()) {
            catalog = json.readValue(in, Catalog.class);
        }
        transaction.executeWithoutResult(status -> catalog.courses().forEach(this::upgradeLessons));
        // Demo prices arrived with payments: set them once on existing demo courses, never again (a trainer
        // who later makes a course free keeps it free)
        transaction.executeWithoutResult(status -> {
            if (!settings.existsById(PRICES_APPLIED)) {
                catalog.courses().stream().filter(c -> c.priceCents() != null).forEach(seed ->
                        courses.findBySlug(seed.slug()).filter(c -> c.getPriceCents() == null)
                                .ifPresent(c -> c.setPriceCents(seed.priceCents())));
                settings.save(new AppSetting(PRICES_APPLIED, Instant.now().toString()));
            }
        });
        List<CourseSeed> missing = catalog.courses().stream().filter(c -> !courses.existsBySlug(c.slug())).toList();
        if (missing.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            catalog.categories().forEach(this::ensureCategory);
            catalog.trainers().forEach(this::ensureTrainer);
        });

        for (CourseSeed seed : missing) {
            // Files first, outside the course transaction: storage can be slow or not ready yet
            Long uploaderId = users.findByEmailIgnoreCase(seed.trainer()).map(User::getId).orElseThrow();
            Map<String, Long> files = new HashMap<>();
            seed.modules().stream().flatMap(m -> m.lessons().stream()).filter(l -> l.file() != null)
                    .forEach(l -> files.put(l.file(), upload(l.file(), uploaderId)));
            transaction.executeWithoutResult(status -> courses.save(course(seed, files)));
            log.info("Demo course inserted: {}", seed.title());
        }
    }

    /**
     * Demo lessons already in the database get the current text when they still hold an earlier demo version.
     * A lesson a trainer edited no longer matches any earlier version and is left alone.
     */
    private void upgradeLessons(CourseSeed seed) {
        courses.findBySlug(seed.slug()).ifPresent(course -> {
            // Objectives and skills arrived after the first demo courses: fill them where still empty
            if (course.getObjectives() == null && seed.objectives() != null) {
                course.setObjectives(CourseTexts.joinLines(seed.objectives()));
            }
            if (course.getSkills() == null && seed.skills() != null) {
                course.setSkills(CourseTexts.joinSkills(seed.skills()));
            }
            Map<String, LessonSeed> byTitle = new HashMap<>();
            seed.modules().forEach(m -> m.lessons().forEach(l -> byTitle.put(l.title(), l)));
            int upgraded = 0;
            for (CourseModule module : course.getModules()) {
                for (Lesson lesson : module.getLessons()) {
                    LessonSeed current = byTitle.get(lesson.getTitle());
                    if (current == null || current.previousContents() == null || lesson.getContent() == null) {
                        continue;
                    }
                    String content = lesson.getContent().strip();
                    if (current.previousContents().stream().anyMatch(old -> old.strip().equals(content))) {
                        lesson.setContent(current.content());
                        upgraded++;
                    }
                }
            }
            if (upgraded > 0) {
                log.info("Demo course \"{}\": {} lessons updated", seed.title(), upgraded);
            }
        });
    }

    private void ensureCategory(CategorySeed seed) {
        if (categories.findBySlug(seed.slug()).isEmpty() && !categories.existsByNameIgnoreCase(seed.name())) {
            categories.save(new Category(seed.name(), seed.slug()));
        }
    }

    private void ensureTrainer(TrainerSeed seed) {
        if (users.findByEmailIgnoreCase(seed.email()).isEmpty()) {
            User trainer = new User(seed.email(), encoder.encode(seed.password()), seed.firstName(), seed.lastName(), Role.FORMATEUR);
            trainer.setBio(seed.bio());
            users.save(trainer);
        }
    }

    /** Uploads a file of the demo catalog; null when storage is unavailable (the lesson then becomes a text lesson). */
    private Long upload(String file, Long uploaderId) {
        String contentType = file.endsWith(".pdf") ? "application/pdf" : "video/mp4";
        for (int attempt = 1; attempt <= 3; attempt++) {
            try (InputStream in = new ClassPathResource("seed/" + file).getInputStream()) {
                storage.ensureBucket(); // the application normally creates it once started, after this runner
                return media.upload(uploaderId, file, contentType, in).id();
            } catch (IOException | RuntimeException e) {
                log.info("Demo file {} not uploaded yet (attempt {}): {}", file, attempt, e.getMessage());
                try {
                    Thread.sleep(2_000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        log.warn("Demo file {} not uploaded: its lesson is created as a text lesson", file);
        return null;
    }

    private Course course(CourseSeed seed, Map<String, Long> files) {
        Course course = new Course();
        course.setTitle(seed.title());
        course.setSlug(seed.slug());
        course.setShortDescription(seed.shortDescription());
        course.setDescription(seed.description());
        course.setPriceCents(seed.priceCents());
        if (seed.objectives() != null) {
            course.setObjectives(CourseTexts.joinLines(seed.objectives()));
        }
        if (seed.skills() != null) {
            course.setSkills(CourseTexts.joinSkills(seed.skills()));
        }
        course.setLevel(CourseLevel.valueOf(seed.level()));
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(Instant.now());
        course.setEstimatedDurationMinutes(seed.estimatedMinutes());
        course.setTrainer(users.findByEmailIgnoreCase(seed.trainer()).orElseThrow());
        course.setCategory(categories.findBySlug(seed.category()).orElse(null));

        for (ModuleSeed m : seed.modules()) {
            CourseModule module = new CourseModule(m.title(), m.description());
            for (LessonSeed l : m.lessons()) {
                Long mediaId = l.file() == null ? null : files.get(l.file());
                LessonType type = l.file() != null && mediaId == null ? LessonType.TEXT : LessonType.valueOf(l.type());
                int seconds = l.durationMinutes() == null ? 300 : l.durationMinutes() * 60;
                Lesson lesson = new Lesson(l.title(), type, l.content(), seconds);
                lesson.setPreview(l.preview());
                if (mediaId != null) {
                    lesson.setMedia(mediaFiles.getReferenceById(mediaId));
                }
                module.addLesson(lesson);
            }
            for (QuizSeed q : m.quizzes() == null ? List.<QuizSeed>of() : m.quizzes()) {
                module.addQuiz(quiz(q));
            }
            course.addModule(module);
        }
        return course;
    }

    private static Quiz quiz(QuizSeed seed) {
        Quiz quiz = new Quiz(seed.title(), seed.description(), seed.passingScore());
        quiz.setMaxAttempts(seed.maxAttempts());
        quiz.setTimeLimitSeconds(seed.timeLimitMinutes() == null ? null : seed.timeLimitMinutes() * 60);
        for (QuestionSeed qs : seed.questions()) {
            Question question = new Question(qs.text(), QuestionType.valueOf(qs.type()), qs.points(), qs.explanation());
            qs.choices().forEach(c -> question.addChoice(new Choice(c.text(), c.correct())));
            quiz.addQuestion(question);
        }
        return quiz;
    }
}
