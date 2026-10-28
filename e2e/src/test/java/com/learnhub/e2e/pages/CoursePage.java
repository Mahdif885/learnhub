package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Public course page. */
public class CoursePage extends BasePage {

    public CoursePage(WebDriver driver) {
        super(driver);
    }

    public CoursePage waitUntilLoaded(String title) {
        wait.until(ExpectedConditions.textToBe(testId("course-title"), title));
        return this;
    }

    /** Enrolls; the app then opens the first lesson. */
    public LessonPage enroll() {
        clickable("enroll").click();
        wait.until(ExpectedConditions.urlContains("/learn/"));
        return new LessonPage(driver).waitUntilLoaded();
    }
}
