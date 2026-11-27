package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class CatalogPage extends BasePage {

    public CatalogPage(WebDriver driver) {
        super(driver);
    }

    public CatalogPage open(String baseUrl) {
        driver.get(baseUrl + "/catalog");
        visible("catalog-search");
        return this;
    }

    /** Searches, waits for the course to appear and opens its page. */
    public CoursePage openCourse(String title) {
        type("catalog-search", title);
        By card = By.xpath("//*[@data-testid='course-card'][.//h2[normalize-space()=\"" + title + "\"]]");
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(card));
        element.click();
        return new CoursePage(driver).waitUntilLoaded(title);
    }
}
