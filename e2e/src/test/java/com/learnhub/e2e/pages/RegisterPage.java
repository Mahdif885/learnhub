package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;

public class RegisterPage extends BasePage {

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public RegisterPage open(String baseUrl) {
        driver.get(baseUrl + "/register");
        visible("register-email");
        return this;
    }

    public DashboardPage registerAs(String firstName, String lastName, String email, String password, boolean trainer) {
        if (trainer) {
            // MUI hides the real radio input; clicking its visible label selects it, like a user would
            clickable("register-role-formateur").click();
        }
        type("register-firstname", firstName);
        type("register-lastname", lastName);
        type("register-email", email);
        type("register-password", password);
        clickable("register-submit").click();
        return new DashboardPage(driver).waitUntilLoaded();
    }
}
