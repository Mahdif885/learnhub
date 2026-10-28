package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

public class DashboardPage extends BasePage {

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public DashboardPage waitUntilLoaded() {
        visible("dashboard-title");
        return this;
    }

    public String title() {
        return visible("dashboard-title").getText();
    }

    /** Labels of the side navigation links (depend on the role). */
    public List<String> navigationLabels() {
        List<WebElement> links = driver.findElements(By.cssSelector("nav[aria-label='Navigation principale'] a"));
        return links.stream().map(WebElement::getText).filter(text -> !text.isBlank()).toList();
    }

    /** Waits for the WebSocket indicator to report a live connection. */
    public boolean waitForRealtimeConnection() {
        return wait.until(ExpectedConditions.attributeToBe(testId("realtime-status"), "data-state", "connected"));
    }

    public LoginPage logout() {
        clickable("user-menu").click();
        clickable("logout").click();
        LoginPage login = new LoginPage(driver);
        wait.until(ExpectedConditions.urlContains("/login"));
        return login;
    }
}
