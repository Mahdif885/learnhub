package com.learnhub.e2e;

import com.learnhub.e2e.pages.CoursePage;
import com.learnhub.e2e.pages.LessonPage;
import com.learnhub.e2e.pages.LoginPage;
import com.learnhub.e2e.pages.QuestionsInboxPage;
import com.learnhub.e2e.pages.RegisterPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lesson questions and answers, notes, forgotten password, catalog sorting, trainer pages.
 * Uses the demo data (SEED_DATA=true): "Introduction à React" is taught by formateur@learnhub.local.
 */
class NewFeaturesE2ETest extends BaseE2ETest {

    private static final String REACT = "introduction-a-react";

    @Test
    @DisplayName("Un apprenant pose une question sous une leçon, le formateur la retrouve dans ses questions")
    void learnerAsksTrainerSeesIt() {
        new RegisterPage(driver).open(BASE_URL).registerAs("Nour", "Ayari", uniqueEmail("nour"), "Secret123", false);
        driver.get(BASE_URL + "/catalog/" + REACT);
        LessonPage lesson = new CoursePage(driver).enroll();

        String title = "Pourquoi utiliser une clé dans une liste ? " + System.currentTimeMillis();
        lesson.askQuestion(title, "Je ne comprends pas l'avertissement de React sur les clés.");
        assertThat(lesson.questionTitles()).contains(title);

        // Private notes are saved automatically and come back
        lesson.writeNote("Les clés identifient chaque élément.");
        driver.navigate().refresh();
        assertThat(new LessonPage(driver).waitUntilLoaded().noteText()).isEqualTo("Les clés identifient chaque élément.");

        // The trainer sees it waiting for an answer
        new com.learnhub.e2e.pages.DashboardPage(driver).logout()
                .loginAs("formateur@learnhub.local", "Formateur123!");
        assertThat(new QuestionsInboxPage(driver).open(BASE_URL).waitForQuestion(title)).contains(title);
    }

    @Test
    @DisplayName("Mot de passe oublié : la demande est confirmée sans révéler si le compte existe")
    void forgottenPassword() {
        new LoginPage(driver).open(BASE_URL);
        driver.findElement(By.cssSelector("[data-testid='forgot-link']")).click();
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[data-testid='forgot-email']")))
                .sendKeys("inconnu-" + System.currentTimeMillis() + "@e2e.learnhub.local");
        driver.findElement(By.cssSelector("[data-testid='forgot-submit']")).click();
        assertThat(wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[data-testid='forgot-sent']"))).getText())
                .contains("Si un compte existe");
    }

    @Test
    @DisplayName("Le catalogue se trie et mène à la page publique d'un formateur")
    void catalogSortAndTrainerPage() {
        driver.get(BASE_URL + "/catalog?sort=popular&price=free");
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("a[href='/catalog/" + REACT + "']"))).click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("[data-testid='trainer-link']"))).click();
        assertThat(wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[data-testid='trainer-name']"))).getText())
                .isEqualTo("Sami Ben Ali");
    }
}
