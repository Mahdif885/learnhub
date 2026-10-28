package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;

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
}
