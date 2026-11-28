package com.learnhub.service;

import com.learnhub.domain.Choice;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonType;
import com.learnhub.domain.Question;
import com.learnhub.domain.Quiz;
import com.learnhub.domain.Role;
import com.learnhub.domain.TutorMessage;
import com.learnhub.domain.TutorRole;
import com.learnhub.domain.User;
import com.learnhub.ai.ChatModelClient;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Course content given to the AI tutor, and the conversation sent with it. No storage needed: no PDF here. */
class TutorContextBuilderTest {

    private final TutorContextBuilder builder = new TutorContextBuilder(null);

    @Test
    void containsTheProgramAndLessonsButNeverQuizQuestions() {
        Course course = course();
        String context = builder.build(course, null, 100_000);

        assertThat(context).contains("Introduction à React", "Module 1 : Les bases", "Leçon : Les props (texte)",
                "Quiz : Quiz des bases", "Les props sont en lecture seule");
        assertThat(context).contains("Vidéo sans transcription");
        // Neither the question nor its answers
        assertThat(context).doesNotContain("Que vaut une prop", "Réponse secrète");
    }

    @Test
    void theOpenLessonComesFirstAndTheBudgetIsRespected() {
        Course course = course();
        Lesson hooks = course.getModules().get(1).getLessons().getFirst();

        String context = builder.build(course, hooks, 100_000);
        assertThat(context.indexOf("titre=\"useState\"")).isLessThan(context.indexOf("titre=\"Les props\""));

        // Too little room left for the long lesson: listed as not provided
        String small = builder.build(course, hooks, 2_200);
        assertThat(small).contains("useState ajoute un état local", "n'est pas fourni (cours trop long) : Les props");
        assertThat(small).doesNotContain("Les props sont en lecture seule");
        assertThat(small.length()).isLessThan(2_400);

        // Room for most of it (about 2 300 of its 2 500 characters): its beginning is kept
        String medium = builder.build(course, hooks, 2_800);
        assertThat(medium).contains("Les props sont en lecture seule", "[… suite non incluse]");
        assertThat(medium.length()).isLessThan(2_900);
    }

    @Test
    void conversationAlternatesRolesAndMentionsTheOpenLesson() {
        Course course = course();
        Lesson props = course.getModules().getFirst().getLessons().get(1);
        List<TutorMessage> history = List.of(
                message(TutorRole.ASSISTANT, "orphan answer"),   // dropped: must start with the user
                message(TutorRole.USER, "Question sans réponse"),
                message(TutorRole.USER, "Autre question"),        // merged with the previous one
                message(TutorRole.ASSISTANT, "Réponse"));

        List<ChatModelClient.Message> conversation = TutorService.conversation(history, props, "Et les props ?");

        assertThat(conversation).extracting(ChatModelClient.Message::role).containsExactly("user", "assistant", "user");
        assertThat(conversation.getFirst().text()).isEqualTo("Question sans réponse\n\nAutre question");
        assertThat(conversation.getLast().text()).startsWith("[Leçon ouverte : « Les props »]").endsWith("Et les props ?");
        assertThat(TutorService.instructions(course)).contains("« Introduction à React »", "Ne donne jamais la réponse");
    }

    // ------------------------------------------------------------------ fixtures

    private static long ids = 1;

    private static Course course() {
        Course course = new Course();
        course.setTitle("Introduction à React");
        course.setDescription("Les bases de React.");
        course.setTrainer(new User("t@test.tn", "x", "Sami", "Ben Ali", Role.FORMATEUR));

        CourseModule basics = module(course, "Les bases");
        lesson(basics, "Qu'est-ce que React ?", LessonType.VIDEO, null);
        lesson(basics, "Les props", LessonType.TEXT, "Les props sont en lecture seule. " + "Détail. ".repeat(300));
        Quiz quiz = new Quiz();
        quiz.setTitle("Quiz des bases");
        quiz.setModule(basics);
        Question question = new Question();
        question.setText("Que vaut une prop modifiée ?");
        Choice choice = new Choice();
        choice.setText("Réponse secrète");
        choice.setCorrect(true);
        question.getChoices().add(choice);
        quiz.getQuestions().add(question);
        basics.getQuizzes().add(quiz);

        CourseModule hooks = module(course, "Les hooks");
        lesson(hooks, "useState", LessonType.TEXT, "useState ajoute un état local.");
        return course;
    }

    private static CourseModule module(Course course, String title) {
        CourseModule module = new CourseModule();
        ReflectionTestUtils.setField(module, "id", ids++);
        module.setTitle(title);
        module.setCourse(course);
        course.getModules().add(module);
        return module;
    }

    private static void lesson(CourseModule module, String title, LessonType type, String content) {
        Lesson lesson = new Lesson();
        ReflectionTestUtils.setField(lesson, "id", ids++);
        lesson.setTitle(title);
        lesson.setType(type);
        lesson.setContent(content);
        lesson.setModule(module);
        module.getLessons().add(lesson);
    }

    private static TutorMessage message(TutorRole role, String content) {
        TutorMessage m = new TutorMessage();
        m.setRole(role);
        m.setContent(content);
        return m;
    }
}
