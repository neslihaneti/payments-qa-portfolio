package sat.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;

public class ExamPage {
    private final WebDriver d;
    public ExamPage(WebDriver d) { this.d = d; }
    /** Explicit wait: the exam page is ready when its questions are on the screen. */
    public ExamPage waitUntilLoaded() {
        new WebDriverWait(d, Duration.ofSeconds(10)).until(ExpectedConditions.presenceOfElementLocated(By.id("submit")));
        return this;
    }
    public int questionCount() { return d.findElements(By.tagName("fieldset")).size(); }
    public ExamPage answer(String question, String choice) {
        d.findElement(By.cssSelector("input[name='q" + question + "'][value='" + choice + "']")).click();
        return this;
    }
    public ResultPage submit(Map<String, String> answers) {
        answers.forEach(this::answer);
        new WebDriverWait(d, Duration.ofSeconds(10)).until(ExpectedConditions.elementToBeClickable(By.id("submit"))).click();
        return new ResultPage(d);
    }
}
