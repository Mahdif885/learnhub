package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Quiz rules, player and result. */
public class QuizPage extends BasePage {

    public QuizPage(WebDriver driver) {
        super(driver);
    }

    public QuizPage waitUntilLoaded() {
        visible("quiz-title");
        return this;
    }

    public QuizPage start() {
        clickable("start-quiz").click();
        visible("question");
        return this;
    }

    public String question() {
        return visible("question").getText();
    }

    /** Ticks or selects the answer whose label contains {@code text}. */
    public QuizPage choose(String text) {
        By choice = By.xpath("//*[@data-testid='choice'][contains(normalize-space(.), \"" + text + "\")]");
        wait.until(ExpectedConditions.elementToBeClickable(choice)).click();
        return this;
    }

    public QuizPage next() {
        String current = question();
        clickable("next-question").click();
        wait.until(d -> !question().equals(current));
        return this;
    }

    public QuizPage finish() {
        clickable("finish-quiz").click();
        clickable("confirm-submit").click();
        visible("quiz-result");
        return this;
    }

    public String verdict() {
        return visible("quiz-verdict").getText();
    }

    public String score() {
        return visible("quiz-score").getText();
    }
}
