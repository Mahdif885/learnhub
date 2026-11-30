package com.learnhub.e2e.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** "Mes formations": the trainer's course list. */
public class StudioPage extends BasePage {

    public StudioPage(WebDriver driver) {
        super(driver);
    }

    public StudioPage open(String baseUrl) {
        driver.get(baseUrl + "/studio");
        visible("new-course");
        return this;
    }

    public CourseEditorPage createCourse(String title) {
        clickable("new-course").click();
        type("new-course-title", title);
        clickable("new-course-create").click();
        wait.until(ExpectedConditions.urlMatches(".*/studio/courses/\\d+.*"));
        return new CourseEditorPage(driver).waitUntilLoaded(title);
    }
}
