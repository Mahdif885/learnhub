package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Page Object base. Elements are located by data-testid attributes, which the React code
 * keeps stable on purpose so UI restyling does not break the tests.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    protected static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    protected WebElement visible(String id) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(testId(id)));
    }

    protected WebElement clickable(String id) {
        return wait.until(ExpectedConditions.elementToBeClickable(testId(id)));
    }

    /**
     * Clicks an element once it has stopped moving. A menu grows while it opens: clicking an item during the
     * animation can land on its neighbour ("Mon profil" instead of "Se déconnecter").
     */
    protected void clickWhenStill(String id) {
        org.openqa.selenium.Point[] last = {null};
        wait.until(d -> {
            org.openqa.selenium.Point now = clickable(id).getLocation();
            boolean still = now.equals(last[0]);
            last[0] = now;
            return still;
        });
        clickable(id).click();
    }

    protected void type(String id, String text) {
        WebElement input = visible(id);
        input.clear();
        input.sendKeys(text);
    }
}
