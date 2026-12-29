package sat.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class ResultPage {
    private final WebDriver d;
    public ResultPage(WebDriver d) {
        this.d = d;
        new WebDriverWait(d, Duration.ofSeconds(10)).until(ExpectedConditions.presenceOfElementLocated(By.id("score")));   // explicit wait
    }
    public String correct() { return d.findElement(By.id("correct")).getText(); }
    public String score() { return d.findElement(By.id("score")).getText(); }
}
