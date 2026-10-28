package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open(String baseUrl) {
        driver.get(baseUrl + "/login");
        visible("login-email");
        return this;
    }

    /** For redirects: waits until the app has landed on the login page by itself. */
    public LoginPage waitUntilShown() {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.urlContains("/login"));
        visible("login-email");
        return this;
    }

    public DashboardPage loginAs(String email, String password) {
        submit(email, password);
        return new DashboardPage(driver).waitUntilLoaded();
    }

    public LoginPage submit(String email, String password) {
        type("login-email", email);
        type("login-password", password);
        clickable("login-submit").click();
        return this;
    }

    public String errorMessage() {
        return visible("login-error").getText();
    }
}
