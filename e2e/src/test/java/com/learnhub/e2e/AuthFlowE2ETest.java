package com.learnhub.e2e;

import com.learnhub.e2e.pages.DashboardPage;
import com.learnhub.e2e.pages.LoginPage;
import com.learnhub.e2e.pages.RegisterPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * User journeys around accounts. Relies on the demo accounts inserted by the backend (SEED_DATA=true).
 */
class AuthFlowE2ETest extends BaseE2ETest {

    @Test
    @DisplayName("Un apprenant se connecte et voit son tableau de bord")
    void learnerLogsIn() {
        DashboardPage dashboard = new LoginPage(driver).open(BASE_URL)
                .loginAs("apprenant@learnhub.local", "Apprenant123!");

        assertThat(dashboard.title()).isEqualTo("Bonjour Amira");
        assertThat(dashboard.navigationLabels()).contains("Mes cours").doesNotContain("Mes formations", "Administration");
    }

    @Test
    @DisplayName("Un formateur voit son espace de création et la connexion temps réel s'établit")
    void trainerSeesStudioAndRealtime() {
        DashboardPage dashboard = new LoginPage(driver).open(BASE_URL)
                .loginAs("formateur@learnhub.local", "Formateur123!");

        assertThat(dashboard.navigationLabels()).contains("Mes formations").doesNotContain("Mes cours");
        assertThat(dashboard.waitForRealtimeConnection()).isTrue();
    }

    @Test
    @DisplayName("Un mauvais mot de passe affiche un message d'erreur")
    void wrongPasswordShowsError() {
        LoginPage login = new LoginPage(driver).open(BASE_URL).submit("apprenant@learnhub.local", "mauvais-mdp1");

        assertThat(login.errorMessage()).contains("mot de passe incorrect");
    }

    @Test
    @DisplayName("Un visiteur crée un compte formateur puis se déconnecte")
    void visitorRegistersAsTrainerThenLogsOut() {
        DashboardPage dashboard = new RegisterPage(driver).open(BASE_URL)
                .registerAs("Yasmine", "Khelifi", uniqueEmail("yasmine"), "Secret123", true);

        assertThat(dashboard.title()).isEqualTo("Bonjour Yasmine");
        assertThat(dashboard.navigationLabels()).contains("Mes formations");

        // Signed out on the root: the public home page, with its link to sign in
        dashboard.logout();
        assertThat(driver.findElements(org.openqa.selenium.By.cssSelector("[data-testid='landing-login']"))).isNotEmpty();
        assertThat(driver.findElements(org.openqa.selenium.By.cssSelector("[data-testid='user-menu']"))).isEmpty();
    }

    @Test
    @DisplayName("Une page protégée redirige vers la connexion")
    void protectedPageRedirectsToLogin() {
        driver.get(BASE_URL + "/studio");
        new LoginPage(driver).waitUntilShown();
        assertThat(driver.getCurrentUrl()).endsWith("/login");
    }
}
