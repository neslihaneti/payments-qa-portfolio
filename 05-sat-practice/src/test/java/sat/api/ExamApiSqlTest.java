package sat.api;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.testng.annotations.Test;
import sat.SatApp;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.hamcrest.Matchers.*;
import static org.testng.Assert.*;

/**
 * REST Assured submits an exam; a SQL query checks that the stored result equals what the API returned.
 * (A tester can also run the same SQL check by hand; here it is automated with JDBC.)
 */
public class ExamApiSqlTest {

    /** 4 of 6 answers right -> the API says 66.67; returns {apiScore, dbScore}. */
    private BigDecimal[] submitAndReadBack(boolean buggy) throws Exception {
        SatApp app = new SatApp(buggy);
        int port = app.start(0);
        try {
            RestAssured.baseURI = "http://127.0.0.1"; RestAssured.port = port;
            int examId = RestAssured.given().contentType("application/json").body("{\"student\":\"alice\"}")
                    .post("/api/exam/start").then().statusCode(200).body("questions.size()", equalTo(6))
                    .extract().path("examId");
            Response r = RestAssured.given().contentType("application/json")
                    .body("{\"examId\":" + examId + ",\"student\":\"alice\",\"answers\":{\"1\":\"B\",\"2\":\"C\",\"3\":\"C\",\"4\":\"B\",\"5\":\"A\",\"6\":\"A\"}}")
                    .post("/api/exam/submit");
            r.then().statusCode(200).body("correct", equalTo(4)).body("total", equalTo(6));
            BigDecimal apiScore = new BigDecimal(r.jsonPath().getString("score"));
            try (PreparedStatement p = app.database().prepareStatement(
                    "SELECT score, correct, total FROM exam_results WHERE exam_id = ? AND student = 'alice'")) {
                p.setInt(1, examId);
                ResultSet rs = p.executeQuery();
                assertTrue(rs.next(), "result row must exist");
                assertEquals(rs.getInt("correct"), 4);
                return new BigDecimal[] {apiScore, rs.getBigDecimal("score")};
            }
        } finally {
            app.stop();
        }
    }

    @Test
    public void storedScoreMatchesTheApi() throws Exception {
        BigDecimal[] s = submitAndReadBack(false);
        System.out.println("[api+sql fixed] API score " + s[0] + ", DB score " + s[1]);
        assertEquals(s[1].compareTo(s[0]), 0);
    }

    @Test
    public void sqlCheckCatchesTheTruncatedScore() throws Exception {
        BigDecimal[] s = submitAndReadBack(true);
        System.out.println("[api+sql buggy] API score " + s[0] + ", DB score " + s[1] + " -> mismatch caught");
        assertNotEquals(s[1].compareTo(s[0]), 0, "the buggy build must be caught");
    }
}
