package com.learnhub.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** "Mes certificats" and the public verification page. */
public class CertificatesPage extends BasePage {

    public CertificatesPage(WebDriver driver) {
        super(driver);
    }

    public CertificatesPage open(String baseUrl) {
        driver.get(baseUrl + "/certificates");
        return this;
    }

    /** The certificate card of a course, waiting for it to appear. */
    public WebElement certificateFor(String courseTitle) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(
                "//*[@data-testid='certificate'][.//h2[normalize-space()=\"" + courseTitle + "\"]]")));
    }

    /** Opens the public verification page from a certificate and returns the learner name it shows. */
    public String verify(String courseTitle) {
        certificateFor(courseTitle).findElement(By.cssSelector("[data-testid='verify-link']")).click();
        return visible("certificate-learner").getText();
    }
}
