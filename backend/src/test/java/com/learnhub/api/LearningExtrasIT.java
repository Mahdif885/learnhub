package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Lesson notes, similar courses, code exercises, virtual classes and AI course outlines (Docker required). */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"app.seed.enabled=false", "app.minio.endpoint=http://localhost:1"})
class LearningExtrasIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {};

    @Autowired
    TestRestTemplate http;

    @Test
    void notesArePrivateAndFollowTheProgramme() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        String other = signUp("APPRENANT");
        Map<String, Object> course = course(trainer, "Notes " + UUID.randomUUID(), List.of("SQL"));
        Number courseId = (Number) map(course.get("summary")).get("id");
        List<Object> lessons = list(map(list(course.get("modules")).get(0)).get("lessons"));
        Number first = (Number) map(lessons.get(0)).get("id");
        Number second = (Number) map(lessons.get(1)).get("id");

        // Not enrolled: the lesson is closed, so is its note
        assertThat(call(HttpMethod.GET, "/api/lessons/" + second + "/note", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/lessons/" + second + "/study-aid", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", other, null);

        // Revision material: none yet, and a lesson this short cannot have any
        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/study-aid", learner, null).getBody())
                .containsEntry("available", false).containsEntry("canGenerate", false);
        assertThat(call(HttpMethod.POST, "/api/lessons/" + first + "/study-aid", learner, null).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/note", learner, null).getBody()).containsEntry("content", "");
        call(HttpMethod.PUT, "/api/lessons/" + second + "/note", learner, Map.of("content", "[02:15] revoir les jointures"));
        Map<String, Object> saved = call(HttpMethod.PUT, "/api/lessons/" + first + "/note", learner, Map.of("content", "  Clé primaire = unique  ")).getBody();
        assertThat(saved).containsEntry("content", "Clé primaire = unique");
        assertThat(saved.get("updatedAt")).isNotNull();

        // Programme order, and private
        List<Map<String, Object>> mine = http.exchange("/api/me/notes?courseId=" + courseId, HttpMethod.GET,
                new HttpEntity<>(headers(learner)), LIST).getBody();
        assertThat(mine).extracting(n -> n.get("lessonId")).containsExactly(first.intValue(), second.intValue());
        assertThat(call(HttpMethod.GET, "/api/lessons/" + first + "/note", other, null).getBody()).containsEntry("content", "");

        // Blank deletes
        call(HttpMethod.PUT, "/api/lessons/" + first + "/note", learner, Map.of("content", " "));
        assertThat(http.exchange("/api/me/notes?courseId=" + courseId, HttpMethod.GET, new HttpEntity<>(headers(learner)), LIST)
                .getBody()).hasSize(1);
    }

    @Test
    void similarCoursesShareSkills() {
        String trainer = signUp("FORMATEUR");
        String tag = UUID.randomUUID().toString().substring(0, 6);
        Map<String, Object> sql = course(trainer, "SQL " + tag, List.of("SQL" + tag, "Jointures" + tag));
        course(trainer, "Postgres " + tag, List.of("SQL" + tag, "Jointures" + tag));
        course(trainer, "Python " + tag, List.of("SQL" + tag));
        course(trainer, "Design " + tag, List.of("Figma" + tag));

        String slug = (String) map(sql.get("summary")).get("slug");
        List<Map<String, Object>> related = http.exchange("/api/courses/" + slug + "/related", HttpMethod.GET, null, LIST).getBody();
        assertThat(related).extracting(c -> c.get("title")).startsWith("Postgres " + tag, "Python " + tag)
                .doesNotContain("SQL " + tag);
    }

    @Test
    void codeExercisesKeepTheLearnersCodeAndCompleteTheLesson() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        Map<String, Object> course = course(trainer, "Exercices " + UUID.randomUUID(), List.of("JavaScript"));
        Number courseId = (Number) map(course.get("summary")).get("id");
        Number lesson = (Number) map(list(map(list(course.get("modules")).get(0)).get("lessons")).get(0)).get("id");

        // No exercise yet; then the trainer writes one (another trainer cannot)
        assertThat(call(HttpMethod.GET, "/api/trainer/lessons/" + lesson + "/exercise", trainer, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        Map<String, Object> exercise = Map.of("instructions", "Écrivez double(n).", "starterCode", "function double(n) {}",
                "tests", "test('double', () => expect(double(2)).toBe(4));", "solution", "function double(n) { return n * 2; }");
        assertThat(call(HttpMethod.PUT, "/api/trainer/lessons/" + lesson + "/exercise", signUp("FORMATEUR"), exercise).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, "/api/trainer/lessons/" + lesson + "/exercise", trainer, exercise).getStatusCode()).isEqualTo(HttpStatus.OK);

        // Closed before enrolling; then the learner sees it without the solution
        assertThat(call(HttpMethod.GET, "/api/lessons/" + lesson + "/exercise", learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);
        Map<String, Object> mine = call(HttpMethod.GET, "/api/lessons/" + lesson + "/exercise", learner, null).getBody();
        assertThat(mine).containsEntry("exists", true).containsEntry("passed", false).containsEntry("solution", null);

        // A failing try is kept; a passing one reveals the solution and completes the lesson, and stays passed
        call(HttpMethod.PUT, "/api/lessons/" + lesson + "/exercise/submission", learner, Map.of("code", "function double(n) { return n; }", "passed", false));
        assertThat(call(HttpMethod.GET, "/api/lessons/" + lesson + "/exercise", learner, null).getBody())
                .containsEntry("myCode", "function double(n) { return n; }").containsEntry("passed", false);
        Map<String, Object> passed = call(HttpMethod.PUT, "/api/lessons/" + lesson + "/exercise/submission", learner,
                Map.of("code", "const double = (n) => n * 2;", "passed", true)).getBody();
        assertThat(passed).containsEntry("passed", true).containsEntry("solution", "function double(n) { return n * 2; }");
        assertThat(call(HttpMethod.PUT, "/api/lessons/" + lesson + "/exercise/submission", learner,
                Map.of("code", "oups", "passed", false)).getBody()).containsEntry("passed", true);
        Map<String, Object> lessonView = call(HttpMethod.GET, "/api/lessons/" + lesson, learner, null).getBody();
        assertThat(map(lessonView.get("progress")).get("completed")).isEqualTo(true);
    }

    @Test
    void virtualClassesAreScheduledByTheTrainerAndOpenShortlyBeforeTheStart() {
        String trainer = signUp("FORMATEUR");
        String learner = signUp("APPRENANT");
        String outsider = signUp("APPRENANT");
        Map<String, Object> course = course(trainer, "Classes " + UUID.randomUUID(), List.of("SQL"));
        Number courseId = (Number) map(course.get("summary")).get("id");
        String url = "/api/courses/" + courseId + "/live-classes";
        call(HttpMethod.POST, "/api/courses/" + courseId + "/enroll", learner, null);

        // Only the course's trainer schedules, and only in the future
        Map<String, Object> inTwoDays = Map.of("title", "Questions-réponses", "description", "Apportez vos questions",
                "startsAt", Instant.now().plus(2, ChronoUnit.DAYS).toString(), "durationMinutes", 60);
        assertThat(call(HttpMethod.POST, url, signUp("FORMATEUR"), inTwoDays).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, url, learner, inTwoDays).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, url, trainer, Map.of("title", "Hier", "startsAt",
                Instant.now().minus(1, ChronoUnit.DAYS).toString(), "durationMinutes", 60)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<Map<String, Object>> created = call(HttpMethod.POST, url, trainer, inTwoDays);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat((String) created.getBody().get("joinUrl")).startsWith("https://meet.jit.si/LearnHub-");
        call(HttpMethod.POST, url, trainer, Map.of("title", "Dans cinq minutes",
                "startsAt", Instant.now().plus(5, ChronoUnit.MINUTES).toString(), "durationMinutes", 30));

        // The learner sees both, soonest first; the room address only comes 15 minutes before the start
        Map<String, Object> seen = call(HttpMethod.GET, url, learner, null).getBody();
        assertThat(seen).containsEntry("canSchedule", false);
        List<Object> upcoming = list(seen.get("upcoming"));
        assertThat(upcoming).hasSize(2);
        assertThat(map(upcoming.get(0))).containsEntry("title", "Dans cinq minutes");
        assertThat(map(upcoming.get(0)).get("joinUrl")).isNotNull();
        assertThat(map(upcoming.get(1)).get("joinUrl")).isNull();
        assertThat(map(upcoming.get(1)).get("joinableAt")).isNotNull();
        // The trainer always has it, to open the room
        List<Object> hosted = list(call(HttpMethod.GET, url, trainer, null).getBody().get("upcoming"));
        assertThat(hosted).allSatisfy(c -> assertThat(map(c).get("joinUrl")).isNotNull());

        // Home page of the learner, notification; nothing for someone who is not enrolled
        List<Map<String, Object>> mine = http.exchange("/api/me/live-classes", HttpMethod.GET, new HttpEntity<>(headers(learner)), LIST).getBody();
        assertThat(mine).extracting(c -> c.get("title")).containsExactly("Dans cinq minutes", "Questions-réponses");
        assertThat(http.exchange("/api/me/live-classes", HttpMethod.GET, new HttpEntity<>(headers(outsider)), LIST).getBody()).isEmpty();
        assertThat(call(HttpMethod.GET, url, outsider, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        await().untilAsserted(() -> assertThat(list(call(HttpMethod.GET, "/api/me/notifications", learner, null).getBody().get("items")))
                .extracting(n -> map(n).get("type")).contains("LIVE_CLASS_SCHEDULED"));

        // Cancelling
        Number id = (Number) created.getBody().get("id");
        assertThat(call(HttpMethod.DELETE, url + "/" + id, learner, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.DELETE, url + "/" + id, trainer, null).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(list(call(HttpMethod.GET, url, learner, null).getBody().get("upcoming"))).hasSize(1);
    }

    @Test
    void aReviewedPlanBecomesADraftCourseWithItsChecklist() {
        String trainer = signUp("FORMATEUR");
        String title = "Plan IA " + UUID.randomUUID();
        Map<String, Object> outline = Map.of("title", title, "shortDescription", "Interrogez une base.", "level", "BEGINNER",
                "objectives", List.of("Écrire une requête", "Filtrer des lignes", "Relier deux tables"), "skills", List.of("SQL"),
                "modules", List.of(
                        Map.of("title", "Premières requêtes", "lessons", List.of(
                                Map.of("title", "SELECT", "summary", "Choisir des colonnes."), Map.of("title", "WHERE"))),
                        Map.of("title", "Relier les tables", "lessons", List.of(Map.of("title", "INNER JOIN", "summary", "Associer.")))));

        // Learners cannot; a plan without a module is refused
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/from-outline", signUp("APPRENANT"), outline).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/from-outline", trainer,
                Map.of("title", title, "level", "BEGINNER", "modules", List.of())).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<Map<String, Object>> created = call(HttpMethod.POST, "/api/trainer/courses/from-outline", trainer, outline);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> summary = map(created.getBody().get("summary"));
        assertThat(summary).containsEntry("title", title).containsEntry("status", "DRAFT").containsEntry("moduleCount", 2)
                .containsEntry("lessonCount", 3);
        assertThat(list(created.getBody().get("objectives"))).hasSize(3);
        List<Object> lessons = list(map(list(created.getBody().get("modules")).get(0)).get("lessons"));
        assertThat(lessons).extracting(l -> map(l).get("title") + " " + map(l).get("type")).containsExactly("SELECT TEXT", "WHERE TEXT");
        // The summary is the starting point of the lesson's text
        Map<String, Object> first = call(HttpMethod.GET, "/api/trainer/lessons/" + map(lessons.get(0)).get("id"), trainer, null).getBody();
        assertThat((String) first.get("content")).startsWith("Choisir des colonnes.");

        // "Prêt à publier ?": the two required points are done, the cover, category, quiz... are not
        Number id = (Number) summary.get("id");
        Map<String, Object> readiness = call(HttpMethod.GET, "/api/trainer/courses/" + id + "/readiness", trainer, null).getBody();
        assertThat(readiness).containsEntry("canPublish", true).containsEntry("total", 9).containsEntry("done", 4);
        assertThat(list(readiness.get("items"))).filteredOn(i -> Boolean.TRUE.equals(map(i).get("done")))
                .extracting(i -> map(i).get("key")).containsExactly("HAS_LESSON", "MEDIA_COMPLETE", "SHORT_DESCRIPTION", "OBJECTIVES");
        assertThat(call(HttpMethod.GET, "/api/trainer/courses/" + id + "/readiness", signUp("FORMATEUR"), null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // An empty course cannot be published, and says so
        Number empty = (Number) map(call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", "Vide " + UUID.randomUUID(), "level", "BEGINNER")).getBody().get("summary")).get("id");
        assertThat(call(HttpMethod.GET, "/api/trainer/courses/" + empty + "/readiness", trainer, null).getBody())
                .containsEntry("canPublish", false).containsEntry("done", 1);
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/" + empty + "/publish", trainer, null).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.POST, "/api/trainer/courses/" + id + "/publish", trainer, null).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, Object> course(String trainer, String title, List<String> skills) {
        Map<String, Object> created = call(HttpMethod.POST, "/api/trainer/courses", trainer,
                Map.of("title", title, "level", "BEGINNER", "skills", skills)).getBody();
        Number id = (Number) map(created.get("summary")).get("id");
        Number moduleId = (Number) call(HttpMethod.POST, "/api/trainer/courses/" + id + "/modules", trainer, Map.of("title", "M")).getBody().get("id");
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L1", "type", "TEXT", "content", "x"));
        call(HttpMethod.POST, "/api/trainer/modules/" + moduleId + "/lessons", trainer, Map.of("title", "L2", "type", "TEXT", "content", "y"));
        call(HttpMethod.POST, "/api/trainer/courses/" + id + "/publish", trainer, null);
        return call(HttpMethod.GET, "/api/trainer/courses/" + id, trainer, null).getBody();
    }

    private String signUp(String role) {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.tn";
        var body = Map.of("email", email, "password", "Secret123", "firstName", "Nour", "lastName", "Amri", "role", role);
        return http.postForEntity("/api/auth/register", body, AuthResponse.class).getBody().token();
    }

    private HttpHeaders headers(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private ResponseEntity<Map<String, Object>> call(HttpMethod method, String url, String token, Object body) {
        return http.exchange(url, method, new HttpEntity<>(body, headers(token)), JSON);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        return (List<Object>) value;
    }
}
