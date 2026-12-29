package sat.bdd;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import sat.ui.*;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.testng.Assert.*;

public class ExamSteps {
    private WebDriver driver;
    private ExamPage exam;
    private LoginPage login;
    private ResultPage result;
    private final Map<String, String> answers = new LinkedHashMap<>();

    @Before public void open() { driver = Browser.chrome(); }
    @After public void close() { driver.quit(); }

    @Given("the student {string} signs in")
    public void signIn(String student) throws Exception { exam = new LoginPage(driver).open(Browser.baseUrl()).signIn(student, "pass").waitUntilLoaded(); }

    @Given("the student {string} signs in with password {string}")
    public void signInWith(String student, String password) throws Exception { login = new LoginPage(driver).open(Browser.baseUrl()); login.signIn(student, password); }

    @When("the student answers the questions {string}")
    public void answer(String list) { for (String kv : list.split(",")) { String[] p = kv.split("="); answers.put(p[0], p[1]); } }

    @When("submits the exam")
    public void submit() { result = exam.submit(answers); }

    @Then("the screen shows {string} and {string}")
    public void shows(String correct, String score) {
        System.out.println("[bdd] " + result.correct() + ", " + result.score());
        assertEquals(result.correct(), correct);
        assertEquals(result.score(), score);
    }

    @Then("the sign-in error is shown")
    public void error() { assertTrue(login.errorShown()); }
}
