package casemgmt.karate;

import casemgmt.api.CaseApi;
import com.intuit.karate.Results;
import com.intuit.karate.Runner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Runs the same error-code feature against the fixed API (must pass) and the buggy API (must catch the bug). */
class ErrorCodesTest {

    private Results runAgainst(boolean buggy) throws Exception {
        CaseApi api = new CaseApi(buggy);
        int port = api.start();
        try {
            return Runner.path("classpath:casemgmt/karate/error-codes.feature")
                    .systemProperty("baseUrl", "http://127.0.0.1:" + port)
                    .reportDir("target/karate-reports-" + (buggy ? "buggy" : "fixed"))
                    .outputCucumberJson(false)
                    .parallel(1);
        } finally {
            api.stop();
        }
    }

    @Test
    void fixedApiReturnsTheDocumentedErrorCodes() throws Exception {
        Results r = runAgainst(false);
        System.out.println("FIXED API: " + r.getScenariosPassed() + " passed, " + r.getScenariosFailed() + " failed");
        assertEquals(0, r.getFailCount(), r.getErrorMessages());
    }

    @Test
    void karateCatchesTheBuggyApi() throws Exception {
        Results r = runAgainst(true);
        System.out.println("BUGGY API: " + r.getScenariosPassed() + " passed, " + r.getScenariosFailed() + " failed");
        System.out.println(r.getErrorMessages());
        // Exactly the two invalid-BIC rows fail. The buggy API does not validate BICs first:
        // a short sender BIC crashes the handler (500), an invalid receiver BIC slips through to a later check (409).
        assertEquals(2, r.getFailCount());
        org.junit.jupiter.api.Assertions.assertTrue(r.getErrorMessages().contains("status code was: 500, expected: 422"));
    }
}
