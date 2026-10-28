package com.learnhub.e2e;

import com.learnhub.e2e.pages.CatalogPage;
import com.learnhub.e2e.pages.QuizPage;
import com.learnhub.e2e.pages.RegisterPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A new learner passes the quiz of the demo course "Introduction à React" (SEED_DATA=true).
 * A fresh account is used each run, since the quiz allows 3 attempts per learner.
 */
class QuizE2ETest extends BaseE2ETest {

    @Test
    @DisplayName("Un apprenant passe le quiz et obtient sa note instantanément")
    void learnerPassesTheQuiz() {
        new RegisterPage(driver).open(BASE_URL).registerAs("Lina", "Mansour", uniqueEmail("lina"), "Secret123", false);
        new CatalogPage(driver).open(BASE_URL).openCourse("Introduction à React").enroll();

        driver.get(BASE_URL + "/catalog/introduction-a-react");
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(ExpectedConditions.elementToBeClickable(By.cssSelector("[data-testid='outline-quiz']")))
                .click();

        QuizPage quiz = new QuizPage(driver).waitUntilLoaded().start();
        assertThat(quiz.question()).isEqualTo("React est principalement :");

        quiz.choose("Une bibliothèque pour construire des interfaces").next()
                .choose("transmises par le composant parent")
                .choose("en lecture seule")
                .next()
                .choose("Faux")
                .finish();

        assertThat(quiz.verdict()).isEqualTo("Quiz réussi");
        assertThat(quiz.score()).isEqualTo("100 %");
    }
}
