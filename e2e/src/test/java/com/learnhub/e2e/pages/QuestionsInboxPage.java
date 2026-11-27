package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/** The trainer's questions inbox (/studio/questions). */
public class QuestionsInboxPage extends BasePage {

    public QuestionsInboxPage(WebDriver driver) {
        super(driver);
    }

    public QuestionsInboxPage open(String baseUrl) {
        driver.get(baseUrl + "/studio/questions");
        visible("inbox");
        return this;
    }

    /** Waits until a question with this title is waiting for an answer. */
    public List<String> waitForQuestion(String title) {
        wait.until(d -> titles().contains(title));
        return titles();
    }

    public List<String> titles() {
        return driver.findElements(testId("inbox-item")).stream()
                .map(item -> item.findElement(By.cssSelector("h2")).getText().strip())
                .toList();
    }
}
