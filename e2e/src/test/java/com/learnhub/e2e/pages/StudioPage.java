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
            org.openqa.selenium.JavascriptExecutor js = (org.openqa.selenium.JavascriptExecutor) driver;
            js.executeScript("window.__log = [];"
                    + "['pointerdown','mousedown','mouseup','click','keydown','focusin'].forEach(t => document.addEventListener(t, e => window.__log.push(t + ':' + e.target.tagName + (e.target.dataset && e.target.dataset.testid ? '#' + e.target.dataset.testid : '') + (e.key ? ' ' + e.key : '')), true));"
                    + "new MutationObserver(ms => ms.forEach(m => { m.addedNodes.forEach(n => n.nodeType === 1 && window.__log.push('+' + n.tagName + '.' + String(n.className).slice(0, 40) + ' role=' + (n.querySelector && n.querySelector('[role=dialog]') ? 'dialog' : '-')));"
                    + " m.removedNodes.forEach(n => n.nodeType === 1 && window.__log.push('-' + n.tagName + '.' + String(n.className).slice(0, 40))); })).observe(document.body, {childList: true, subtree: true});"
                    + "window.addEventListener('error', e => window.__log.push('error ' + e.message));");
            clickable("new-course").click();
            try { Thread.sleep(1500); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            System.out.println("[e2e] second click (Selenium): " + js.executeScript("const l = window.__log.join(' | '); window.__log = []; return l + ' => dialogs=' + document.querySelectorAll('[role=dialog]').length;"));
            js.executeScript("document.querySelector(\"[data-testid='new-course']\").click();");
            try { Thread.sleep(1500); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            System.out.println("[e2e] third click (JavaScript): " + js.executeScript("const l = window.__log.join(' | '); window.__log = []; return l.slice(0, 1500) + ' => dialogs=' + document.querySelectorAll('[role=dialog]').length;"));
        }
        type("new-course-title", title);
        clickable("new-course-create").click();
        wait.until(ExpectedConditions.urlMatches(".*/studio/courses/\\d+.*"));
        return new CourseEditorPage(driver).waitUntilLoaded(title);
    }
}
