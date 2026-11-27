package com.learnhub.config;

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
import com.learnhub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Inserts demo accounts and a sample course on an empty database (app.seed.enabled=true).
 *
 * <pre>
 * admin@learnhub.local     / Admin123!   (ADMIN)
 * formateur@learnhub.local / Formateur123! (FORMATEUR)
 * apprenant@learnhub.local / Apprenant123! (APPRENANT)
 * </pre>
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final PasswordEncoder encoder;

    public DataSeeder(AppProperties properties, UserRepository users, CategoryRepository categories,
                      CourseRepository courses, PasswordEncoder encoder) {
        this.properties = properties;
        this.users = users;
        this.categories = categories;
        this.courses = courses;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.seed().enabled() || users.count() > 0) {
            return;
        }
        users.save(new User("admin@learnhub.local", encoder.encode("Admin123!"), "Admin", "LearnHub", Role.ADMIN));
        User trainer = users.save(new User("formateur@learnhub.local", encoder.encode("Formateur123!"), "Sami", "Ben Ali", Role.FORMATEUR));
        users.save(new User("apprenant@learnhub.local", encoder.encode("Apprenant123!"), "Amira", "Trabelsi", Role.APPRENANT));

        Category web = categories.save(new Category("Développement Web", "developpement-web"));
        categories.save(new Category("Data & IA", "data-ia"));
        categories.save(new Category("Design", "design"));

        courses.save(sampleCourse(trainer, web));
        log.info("Demo data inserted (3 accounts, 3 categories, 1 course)");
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
        Lesson intro = new Lesson("Qu'est-ce que React ?", LessonType.TEXT,
                "React est une bibliothèque JavaScript pour construire des interfaces utilisateur à partir de composants.", 300);
        intro.setPreview(true); // free preview: visible before enrolling
        basics.addLesson(intro);
        basics.addLesson(new Lesson("JSX et composants", LessonType.TEXT,
                "Le JSX permet d'écrire du balisage dans JavaScript. Un composant est une fonction qui retourne du JSX.", 600));
        basics.addLesson(new Lesson("Les props", LessonType.TEXT,
                "Les props sont les paramètres d'un composant, transmis par son parent.", 600));
        basics.addQuiz(basicsQuiz());
        course.addModule(basics);

        CourseModule state = new CourseModule("État et hooks", "useState, useEffect");
        state.addLesson(new Lesson("useState", LessonType.TEXT,
                "useState ajoute une variable d'état locale à un composant fonctionnel.", 900));
        state.addLesson(new Lesson("useEffect", LessonType.TEXT,
                "useEffect synchronise un composant avec un système externe (API, timer, abonnement).", 900));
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
}
