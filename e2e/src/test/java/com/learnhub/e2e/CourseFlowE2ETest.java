package com.learnhub.e2e;

import com.learnhub.e2e.pages.CatalogPage;
import com.learnhub.e2e.pages.CertificatesPage;
import com.learnhub.e2e.pages.CourseEditorPage;
import com.learnhub.e2e.pages.DashboardPage;
import com.learnhub.e2e.pages.LessonPage;
import com.learnhub.e2e.pages.LoginPage;
import com.learnhub.e2e.pages.StudioPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Main journey of the platform: a trainer builds and publishes a course, a learner finds it,
 * enrolls and follows its lessons. Uses the demo accounts (SEED_DATA=true).
 */
class CourseFlowE2ETest extends BaseE2ETest {

    @Test
    @DisplayName("Un formateur publie un cours, un apprenant s'y inscrit, suit les leçons, termine le cours et obtient son certificat")
    void trainerPublishesLearnerFollows() {
        String title = "Git en pratique " + System.currentTimeMillis();

        // Trainer builds the course
        new LoginPage(driver).open(BASE_URL).loginAs("formateur@learnhub.local", "Formateur123!");
        CourseEditorPage editor = new StudioPage(driver).open(BASE_URL).createCourse(title);
        assertThat(editor.status()).isEqualTo("Brouillon");

        editor.addModule("Les bases")
                .addTextLesson("Créer un dépôt", "Utilisez git init dans le dossier du projet.", true)
                .addTextLesson("Premier commit", "Ajoutez vos fichiers avec git add puis git commit.", false)
                .publish();
        assertThat(editor.lessonTitles()).hasSize(2);
        assertThat(editor.status()).isEqualTo("Publié");

        new DashboardPage(driver).logout();

        // Learner finds it, enrolls, follows the lessons in order
        new LoginPage(driver).open(BASE_URL).loginAs("apprenant@learnhub.local", "Apprenant123!");
        LessonPage lesson = new CatalogPage(driver).open(BASE_URL).openCourse(title).enroll();

        assertThat(lesson.title()).isEqualTo("Créer un dépôt");
        assertThat(lesson.content()).contains("git init");

        // Progress: one lesson out of two completed
        assertThat(lesson.courseProgress()).startsWith("0 %");
        lesson.markCompleted("50 %");

        lesson.next();
        assertThat(lesson.title()).isEqualTo("Premier commit");
        lesson.markCompleted("100 %");

        // The finished course gives a certificate, publicly verifiable
        CertificatesPage certificates = new CertificatesPage(driver).open(BASE_URL);
        assertThat(certificates.certificateFor(title).getText()).contains("LH-");
        assertThat(certificates.verify(title)).isEqualTo("Amira Trabelsi");

        // Back on the dashboard, the bell announces the completion and the certificate
        DashboardPage dashboard = new DashboardPage(driver).open(BASE_URL);
        assertThat(dashboard.waitForUnreadNotifications()).startsWith("Notifications,");
    }
}
