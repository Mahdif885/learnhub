package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/** Course editor: program (modules, lessons) and publication. */
public class CourseEditorPage extends BasePage {

    public CourseEditorPage(WebDriver driver) {
        super(driver);
    }

    public CourseEditorPage waitUntilLoaded(String title) {
        wait.until(ExpectedConditions.textToBe(testId("editor-title"), title));
        return this;
    }

    public CourseEditorPage addModule(String title) {
        int before = driver.findElements(testId("module")).size();
        // The "add module" button is the last one: there is one in the empty state, one under the list otherwise
        List<WebElement> buttons = driver.findElements(testId("add-module"));
        buttons.get(buttons.size() - 1).click();
        type("module-title", title);
        clickable("module-save").click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(testId("module-title")));
        wait.until(ExpectedConditions.numberOfElementsToBe(testId("module"), before + 1));
        return this;
    }

    /** Adds a text lesson to the last module. */
    public CourseEditorPage addTextLesson(String title, String content, boolean preview) {
        int before = driver.findElements(testId("lesson-row")).size();
        List<WebElement> buttons = driver.findElements(testId("add-lesson"));
        buttons.get(buttons.size() - 1).click();
        clickable("lesson-type-text").click();
        type("lesson-title", title);
        type("lesson-content", content);
        if (preview) {
            driver.findElement(By.xpath("//label[contains(., 'Aperçu gratuit')]")).click();
        }
        clickable("lesson-save").click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(testId("lesson-title")));
        wait.until(ExpectedConditions.numberOfElementsToBe(testId("lesson-row"), before + 1));
        return this;
    }

    public List<String> lessonTitles() {
        return driver.findElements(testId("lesson-row")).stream().map(WebElement::getText).toList();
    }

    public CourseEditorPage publish() {
        // The button is at the top of the page: after adding lessons the page is scrolled, and the fixed top bar covers it
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0);");
        clickable("publish").click();
        wait.until(ExpectedConditions.textToBe(testId("course-status"), "Publié"));
        return this;
    }

    public String status() {
        return visible("course-status").getText();
    }
}
