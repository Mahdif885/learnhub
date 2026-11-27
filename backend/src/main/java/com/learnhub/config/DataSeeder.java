package com.learnhub.config;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import com.learnhub.repository.CategoryRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.MediaFileRepository;
import com.learnhub.repository.UserRepository;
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
 *   <li>On an empty database: the three demo accounts and the "Introduction à React" course</li>
 *   <li>On every start: the demo courses of {@code seed/demo-courses.json} that are missing (matched by slug),
 *       with their trainers and categories. An existing database therefore receives new demo courses
 *       without being reset, and a course deleted on purpose comes back only if its slug is free.</li>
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

    public DataSeeder(AppProperties properties, UserRepository users, CategoryRepository categories,
                      CourseRepository courses, LessonRepository lessons, MediaFileRepository mediaFiles,
                      MediaService media, StorageService storage, PasswordEncoder encoder, ObjectMapper json,
                      PlatformTransactionManager transactionManager) {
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
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.seed().enabled()) {
            return;
        }
        transaction.executeWithoutResult(status -> seedAccountsAndFirstCourse());
        transaction.executeWithoutResult(status -> enrichReactCourse());
        try {
            seedCatalog();
        } catch (IOException | RuntimeException e) {
            // Demo content must never prevent the application from starting
            log.warn("Demo courses not inserted: {}", e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ accounts and first course

    private void seedAccountsAndFirstCourse() {
        if (users.count() > 0) {
            return;
        }
        users.save(new User("admin@learnhub.local", encoder.encode("Admin123!"), "Admin", "LearnHub", Role.ADMIN));
        User trainer = users.save(new User("formateur@learnhub.local", encoder.encode("Formateur123!"), "Sami", "Ben Ali", Role.FORMATEUR));
        users.save(new User("apprenant@learnhub.local", encoder.encode("Apprenant123!"), "Amira", "Trabelsi", Role.APPRENANT));

        Category web = categories.save(new Category("Développement Web", "developpement-web"));
        categories.save(new Category("Data & IA", "data-ia"));
        categories.save(new Category("Design", "design"));

        courses.save(sampleCourse(trainer, web));
        log.info("Demo accounts and first course inserted");
    }

    private Course sampleCourse(User trainer, Category category) {
        Course course = new Course();
        course.setTitle("Introduction à React");
        course.setSlug("introduction-a-react");
        course.setShortDescription("Les bases de React : composants, props, état et hooks.");
        course.setDescription("Une formation pratique pour construire vos premières interfaces avec React.");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(Instant.now());
        course.setEstimatedDurationMinutes(90);
        course.setTrainer(trainer);
        course.setCategory(category);

        CourseModule basics = new CourseModule("Les fondamentaux", "Composants, JSX et props");
        Lesson intro = new Lesson("Qu'est-ce que React ?", LessonType.TEXT, REACT_INTRO, 300);
        intro.setPreview(true); // free preview: visible before enrolling
        basics.addLesson(intro);
        basics.addLesson(new Lesson("JSX et composants", LessonType.TEXT, REACT_JSX, 600));
        basics.addLesson(new Lesson("Les props", LessonType.TEXT, REACT_PROPS, 600));
        basics.addQuiz(basicsQuiz());
        course.addModule(basics);

        CourseModule state = new CourseModule("État et hooks", "useState, useEffect");
        state.addLesson(new Lesson("useState", LessonType.TEXT, REACT_USE_STATE, 900));
        state.addLesson(new Lesson("useEffect", LessonType.TEXT, REACT_USE_EFFECT, 900));
        course.addModule(state);
        return course;
    }

    private Quiz basicsQuiz() {
        Quiz quiz = new Quiz("Quiz : les fondamentaux", "Vérifiez vos connaissances sur les bases de React.", 70);
        quiz.setMaxAttempts(3);
        quiz.setTimeLimitSeconds(600);

        Question q1 = new Question("React est principalement :", QuestionType.SINGLE_CHOICE, 1,
                "React est une bibliothèque centrée sur la couche vue.");
        q1.addChoice(new Choice("Une bibliothèque pour construire des interfaces", true));
        q1.addChoice(new Choice("Un framework backend", false));
        q1.addChoice(new Choice("Une base de données", false));
        quiz.addQuestion(q1);

        Question q2 = new Question("Quelles affirmations sur les props sont vraies ?", QuestionType.MULTIPLE_CHOICE, 2,
                "Les props viennent du parent et ne doivent pas être modifiées par l'enfant.");
        q2.addChoice(new Choice("Elles sont transmises par le composant parent", true));
        q2.addChoice(new Choice("Elles sont en lecture seule dans le composant enfant", true));
        q2.addChoice(new Choice("Elles remplacent l'état local", false));
        quiz.addQuestion(q2);

        Question q3 = new Question("Le JSX est obligatoire pour utiliser React.", QuestionType.TRUE_FALSE, 1,
                "Le JSX est du sucre syntaxique pour React.createElement, il est recommandé mais pas obligatoire.");
        q3.addChoice(new Choice("Vrai", false));
        q3.addChoice(new Choice("Faux", true));
        quiz.addQuestion(q3);
        return quiz;
    }

    /**
     * The first version of the React course had one-sentence lessons, too thin for the AI tutor.
     * Lessons still holding that original sentence get the full text; lessons a trainer edited are left alone.
     */
    private void enrichReactCourse() {
        Map<String, String> upgrades = Map.of(
                "React est une bibliothèque JavaScript pour construire des interfaces utilisateur à partir de composants.", REACT_INTRO,
                "Le JSX permet d'écrire du balisage dans JavaScript. Un composant est une fonction qui retourne du JSX.", REACT_JSX,
                "Les props sont les paramètres d'un composant, transmis par son parent.", REACT_PROPS,
                "useState ajoute une variable d'état locale à un composant fonctionnel.", REACT_USE_STATE,
                "useEffect synchronise un composant avec un système externe (API, timer, abonnement).", REACT_USE_EFFECT);
        courses.findBySlug("introduction-a-react").ifPresent(course -> {
            int updated = 0;
            for (CourseModule module : course.getModules()) {
                for (Lesson lesson : module.getLessons()) {
                    String richer = lesson.getContent() == null ? null : upgrades.get(lesson.getContent().strip());
                    if (richer != null) {
                        lesson.setContent(richer);
                        updated++;
                    }
                }
            }
            if (updated > 0) {
                log.info("Demo course \"Introduction à React\": {} lessons completed", updated);
            }
        });
    }

    // ------------------------------------------------------------------ demo catalog (JSON)

    record Catalog(List<TrainerSeed> trainers, List<CategorySeed> categories, List<CourseSeed> courses) {}

    record TrainerSeed(String email, String password, String firstName, String lastName, String bio) {}

    record CategorySeed(String name, String slug) {}

    record CourseSeed(String slug, String title, String category, String trainer, String level, Integer estimatedMinutes,
                      String shortDescription, String description, List<ModuleSeed> modules) {}

    record ModuleSeed(String title, String description, List<LessonSeed> lessons, List<QuizSeed> quizzes) {}

    record LessonSeed(String title, String type, Integer durationMinutes, String content, boolean preview, String file) {}

    record QuizSeed(String title, String description, int passingScore, Integer maxAttempts, Integer timeLimitMinutes,
                    List<QuestionSeed> questions) {}

    record QuestionSeed(String text, String type, double points, String explanation, List<ChoiceSeed> choices) {}

    record ChoiceSeed(String text, boolean correct) {}

    private void seedCatalog() throws IOException {
        Catalog catalog;
        try (InputStream in = new ClassPathResource(CATALOG).getInputStream()) {
            catalog = json.readValue(in, Catalog.class);
        }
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

    // ------------------------------------------------------------------ React course texts

    private static final String REACT_INTRO = """
            React est une bibliothèque JavaScript, créée par Meta, pour construire des interfaces utilisateur. \
            Elle ne s'occupe que de l'affichage : pour le reste (navigation, appels réseau), on l'associe à d'autres outils.

            L'idée centrale est le composant : un morceau d'interface réutilisable (un bouton, une carte de cours, un \
            formulaire) qui décrit ce qu'il doit afficher en fonction de ses données. On assemble les composants comme \
            des briques pour construire une page entière.

            React est déclaratif : on décrit le résultat voulu pour un état donné, et React met à jour l'écran quand \
            l'état change. On n'a plus à modifier le DOM à la main.

            Pour créer un projet, l'outil le plus courant est Vite : npm create vite@latest mon-app, puis choisir React.""";

    private static final String REACT_JSX = """
            Le JSX est une syntaxe qui permet d'écrire du balisage proche du HTML directement dans JavaScript :
            const titre = <h1>Bonjour</h1>;

            Un composant est une fonction dont le nom commence par une majuscule et qui retourne du JSX :
            function Carte() {
              return <div className="carte">Mon premier composant</div>;
            }

            On l'utilise ensuite comme une balise : <Carte />.

            Quelques différences avec le HTML : on écrit className au lieu de class, toutes les balises doivent être \
            fermées (<img />), et un composant retourne un seul élément racine (on peut entourer plusieurs éléments \
            d'un fragment <>…</>).

            Les accolades insèrent une expression JavaScript : <p>{prenom}</p> affiche la valeur de la variable prenom.

            Le JSX n'est pas obligatoire : c'est du sucre syntaxique transformé en appels à React.createElement, mais \
            il rend le code bien plus lisible.""";

    private static final String REACT_PROPS = """
            Les props (propriétés) sont les paramètres d'un composant. Le parent les transmet comme des attributs :
            <Carte titre="Git" duree={90} />

            Le composant les reçoit dans un objet, souvent déstructuré :
            function Carte({ titre, duree }) {
              return <p>{titre} : {duree} min</p>;
            }

            Les props circulent dans un seul sens, du parent vers l'enfant. Elles sont en lecture seule : un composant \
            ne doit jamais modifier ses props. S'il a besoin d'une valeur qui change, c'est de l'état (useState).

            Pour qu'un enfant prévienne son parent (par exemple d'un clic), le parent lui passe une fonction en prop :
            <Bouton onClick={() => setOuvert(true)} />

            La prop spéciale children contient ce qui est placé entre les balises : <Cadre><p>Texte</p></Cadre>.""";

    private static final String REACT_USE_STATE = """
            useState ajoute une variable d'état locale à un composant fonctionnel. Il renvoie la valeur actuelle et une \
            fonction pour la modifier :
            const [compteur, setCompteur] = useState(0);

            Quand on appelle setCompteur(compteur + 1), React enregistre la nouvelle valeur et réaffiche le composant. \
            Il ne faut jamais modifier l'état directement (compteur = compteur + 1 ne déclenche aucun affichage).

            La mise à jour n'est pas immédiate : la nouvelle valeur est visible au prochain rendu. Quand la nouvelle \
            valeur dépend de l'ancienne, on passe une fonction : setCompteur(c => c + 1).

            Pour un objet ou un tableau, on crée une copie plutôt que de le modifier :
            setPanier([...panier, nouvelArticle]);

            Chaque composant a son propre état : deux <Compteur /> affichés côte à côte comptent indépendamment.""";

    private static final String REACT_USE_EFFECT = """
            useEffect synchronise un composant avec un système externe : un appel à une API, un minuteur, un abonnement \
            à des événements.

            useEffect(() => {
              const id = setInterval(() => setSecondes(s => s + 1), 1000);
              return () => clearInterval(id);
            }, []);

            Le premier argument est la fonction à exécuter après l'affichage. Elle peut retourner une fonction de \
            nettoyage, appelée quand le composant disparaît ou avant que l'effet ne soit relancé.

            Le second argument, le tableau de dépendances, indique quand relancer l'effet : [] une seule fois après le \
            premier affichage, [id] à chaque changement de id, et sans tableau après chaque affichage.

            Un effet ne sert pas à calculer une valeur à partir des props ou de l'état : on la calcule directement \
            pendant le rendu. On réserve useEffect aux échanges avec l'extérieur.""";
}
