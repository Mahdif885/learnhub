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

    // ------------------------------------------------------------------ questions and notes under the lesson

    /** Asks a question under the lesson and waits until it is listed. */
    public LessonPage askQuestion(String title, String body) {
        clickable("tab-qa").click();
        clickable("ask-question").click();
        type("question-title", title);
        type("question-body", body);
        clickable("question-submit").click();
        wait.until(d -> questionTitles().contains(title));
        return this;
    }

    public java.util.List<String> questionTitles() {
        return driver.findElements(testId("question")).stream()
                .map(q -> q.findElement(org.openqa.selenium.By.cssSelector("h3")).getText().strip())
                .toList();
    }

    /** Types a private note and waits until it is saved automatically. */
    public LessonPage writeNote(String text) {
        clickable("tab-notes").click();
        type("note-text", text);
        wait.until(ExpectedConditions.textToBePresentInElementLocated(testId("note-status"), "Enregistré"));
        return this;
    }

    public String noteText() {
        clickable("tab-notes").click();
        return visible("note-text").getAttribute("value");
    }
}
