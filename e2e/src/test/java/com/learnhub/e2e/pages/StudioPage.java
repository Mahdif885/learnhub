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
        // Diagnostic: tell a click that opened nothing from a dialog that opened then closed
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(4))
                    .until(ExpectedConditions.visibilityOfElementLocated(testId("new-course-title")));
        } catch (org.openqa.selenium.TimeoutException e) {
            Object state = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                    "const b = document.querySelector(\"[data-testid='new-course']\"); const r = b.getBoundingClientRect();"
                    + "const top = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2);"
                    + "return 'dialogs=' + document.querySelectorAll('[role=dialog]').length + ' button=' + Math.round(r.x) + ',' + Math.round(r.y)"
                    + " + ' ' + Math.round(r.width) + 'x' + Math.round(r.height) + ' atPoint=' + (top ? top.tagName + '.' + top.className : 'none')"
                    + " + ' active=' + document.activeElement.tagName + ' scroll=' + window.scrollY + ' inner=' + window.innerWidth + 'x' + window.innerHeight;");
            System.out.println("[e2e] first click on new-course opened nothing: " + state);
            clickable("new-course").click();
        }
        type("new-course-title", title);
        clickable("new-course-create").click();
        wait.until(ExpectedConditions.urlMatches(".*/studio/courses/\\d+.*"));
        return new CourseEditorPage(driver).waitUntilLoaded(title);
    }
}
