package sat.ui;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import sat.SatApp;

import java.util.Map;

/** One running app for the UI tests, and a headless Chrome per test (Selenium Manager finds the driver). */
public final class Browser {
    private static String baseUrl;

    public static synchronized String baseUrl() throws Exception {
        if (baseUrl == null) baseUrl = "http://127.0.0.1:" + new SatApp(false).start(0);
        return baseUrl;
    }

    public static WebDriver chrome() {
        ChromeOptions o = new ChromeOptions();
        o.addArguments("--headless=new", "--window-size=1200,900");
        // Chrome warns about leaked passwords in a dialog that headless runs never show, but it blocks every click.
        // One of the demo logins is on the leak list, so the check is off for these tests.
        o.setExperimentalOption("prefs", Map.of("profile.password_manager_leak_detection", false));
        return new ChromeDriver(o);
    }
}
