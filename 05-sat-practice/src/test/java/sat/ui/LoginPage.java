package sat.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage {
    private final WebDriver d;
    public LoginPage(WebDriver d) { this.d = d; }
    public LoginPage open(String baseUrl) { d.get(baseUrl + "/"); return this; }
    public ExamPage signIn(String user, String password) {
        d.findElement(By.id("username")).sendKeys(user);
        d.findElement(By.id("password")).sendKeys(password);
        d.findElement(By.id("login")).click();
        return new ExamPage(d);
    }
    public boolean errorShown() {
        return new org.openqa.selenium.support.ui.WebDriverWait(d, java.time.Duration.ofSeconds(10))
            .until(org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated(By.id("error"))).isDisplayed();
    }
}
