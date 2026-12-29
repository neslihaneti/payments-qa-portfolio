package sat.ui;

import org.openqa.selenium.WebDriver;
import org.testng.annotations.*;

import java.util.Map;

import static org.testng.Assert.assertEquals;

/** Data-driven UI test: one test method, one row per student and answer set (TestNG @DataProvider). */
public class ExamUiTest {
    private WebDriver driver;

    @BeforeMethod public void open() { driver = Browser.chrome(); }
    @AfterMethod(alwaysRun = true) public void close() { driver.quit(); }

    @DataProvider(name = "students")
    public Object[][] students() {
        return new Object[][] {
            {"alice", Map.of("1", "B", "2", "C", "3", "C", "4", "B", "5", "B", "6", "C"), "6 / 6 correct", "Score: 100.00%"},
            {"bob",   Map.of("1", "B", "2", "C", "3", "C", "4", "B", "5", "A", "6", "A"), "4 / 6 correct", "Score: 66.67%"},
            {"cem",   Map.of("1", "A", "4", "B"),                                         "1 / 6 correct", "Score: 16.67%"},
        };
    }

    @Test(dataProvider = "students")
    public void studentSeesTheirScore(String student, Map<String, String> answers, String correct, String score) throws Exception {
        ExamPage exam = new LoginPage(driver).open(Browser.baseUrl()).signIn(student, "pass").waitUntilLoaded();
        assertEquals(exam.questionCount(), 6);
        ResultPage result = exam.submit(answers);
        System.out.println("[ui] " + student + ": " + result.correct() + ", " + result.score());
        assertEquals(result.correct(), correct);
        assertEquals(result.score(), score);
    }
}
