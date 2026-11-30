package com.learnhub.e2e;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.junit.jupiter.api.TestInfo;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

/**
 * Starts a fresh browser for each test.
 *
 * <ul>
 *   <li>Local Chrome by default (Selenium Manager downloads the driver automatically)</li>
 *   <li>Remote Selenium container when {@code -DseleniumUrl=http://localhost:4444} is set;
 *       then use {@code -DbaseUrl=http://frontend} because the browser runs inside Docker</li>
 * </ul>
 * A screenshot of the last state is saved to target/screenshots after each test.
 */
public abstract class BaseE2ETest {

    protected static final String BASE_URL = System.getProperty("baseUrl", "http://localhost:3000").replaceAll("/$", "");
    protected WebDriver driver;

    @BeforeEach
    void startBrowser() throws Exception {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1366,900", "--lang=fr-FR");
        // No password manager: after a login, Chrome's "save password" and "password found in a data breach" bubbles
        // open in the top right corner and swallow the clicks meant for the page (the buttons under them get no event)
        options.setExperimentalOption("prefs", java.util.Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        options.addArguments("--disable-features=PasswordLeakDetection,PasswordManagerOnboarding", "--disable-save-password-bubble");
        if (Boolean.parseBoolean(System.getProperty("headless", "true"))) {
            options.addArguments("--headless=new");
        }
        String remote = System.getProperty("seleniumUrl", "");
        driver = remote.isBlank() ? new ChromeDriver(options) : new RemoteWebDriver(URI.create(remote).toURL(), options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    }

    @AfterEach
    void stopBrowser(TestInfo info) throws Exception {
        if (driver == null) return;
        try {
            // Last state in the log too: the CI log is often all there is to understand a failure
            String text = driver.findElement(org.openqa.selenium.By.tagName("body")).getText().replaceAll("\\s+", " ");
            System.out.println("[e2e] " + info.getDisplayName() + " ended on " + driver.getCurrentUrl() + " :: "
                    + text.substring(0, Math.min(text.length(), 700)));
            driver.manage().logs().get("browser").forEach(entry -> System.out.println("[e2e] console " + entry.getLevel() + " " + entry.getMessage()));
        } catch (RuntimeException e) {
            System.out.println("[e2e] last state not readable: " + e.getMessage());
        }
        try {
            Path dir = Path.of("target", "screenshots");
            Files.createDirectories(dir);
            Path shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            String name = info.getTestClass().map(Class::getSimpleName).orElse("test") + "_"
                    + info.getTestMethod().map(m -> m.getName()).orElse("unknown") + ".png";
            Files.copy(shot, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            driver.quit();
        }
    }

    protected String uniqueEmail(String prefix) {
        return prefix + "." + System.currentTimeMillis() + "@e2e.learnhub.local";
    }
}
