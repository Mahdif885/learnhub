package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Lesson player. */
public class LessonPage extends BasePage {

    public LessonPage(WebDriver driver) {
        super(driver);
    }

    public LessonPage waitUntilLoaded() {
        visible("lesson-title");
        return this;
    }

    public String title() {
        return visible("lesson-title").getText();
    }

    public String content() {
        return visible("lesson-content").getText();
    }

    public LessonPage next() {
        String current = title();
        clickable("next-lesson").click();
        wait.until(d -> !title().equals(current));
        return this;
    }

    /** Marks the lesson completed and waits for the course progress to show {@code expectedPercent}. */
    public LessonPage markCompleted(String expectedPercent) {
        clickable("toggle-complete").click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(testId("toggle-complete"), "non terminée"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(testId("course-progress"), expectedPercent));
        return this;
    }

    public String courseProgress() {
        return visible("course-progress").getText();
    }
}
