package sat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny SAT practice platform (practice reconstruction with invented questions; not the original platform).
 * Web: login -> practice exam -> score page.  API: POST /api/exam/start, POST /api/exam/submit.  Data: H2 (SQL).
 *
 * buggy = true reproduces the defect: the API returns the exact score (e.g. 66.67) but the result is written to the
 * database through an int cast, so the stored score is 66.
 */
public class SatApp {

    static final String[][] QUESTIONS = {   // id, section, text, A, B, C, D, correct
        {"1", "Math", "If 3x + 5 = 20, what is x?", "3", "5", "15", "25", "B"},
        {"2", "Math", "What is 15% of 80?", "8", "10", "12", "15", "C"},
        {"3", "Math", "A rectangle is 4 by 6. What is its area?", "10", "20", "24", "48", "C"},
        {"4", "Reading", "'Meticulous' most nearly means:", "careless", "very careful", "quick", "loud", "B"},
        {"5", "Reading", "'Brief' is the opposite of:", "short", "long", "small", "fast", "B"},
        {"6", "Math", "What is the next number: 2, 4, 8, 16, ...?", "18", "24", "32", "64", "C"},
    };
    static final Map<String, String> STUDENTS = Map.of("alice", "pass", "bob", "pass", "cem", "pass");

    private final boolean buggy;
    private final Connection db;
    private final AtomicInteger nextExam = new AtomicInteger(1);
    private HttpServer server;

    public SatApp(boolean buggy) throws SQLException {
        this.buggy = buggy;
        this.db = DriverManager.getConnection("jdbc:h2:mem:sat" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        try (Statement s = db.createStatement()) {
            s.execute("CREATE TABLE exam_results(exam_id INT PRIMARY KEY, student VARCHAR(20), correct INT, total INT, score DECIMAL(5,2))");
        }
    }

    public Connection database() { return db; }

    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 200);
        server.setExecutor(Executors.newFixedThreadPool(32));
        server.createContext("/", this::web);
        server.createContext("/api/exam/", this::api);
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() { server.stop(0); }

    // ---- scoring and storage -------------------------------------------------------------------
    synchronized Map<String, Object> grade(int examId, String student, Map<String, String> answers) throws SQLException {
        int correct = 0;
        for (String[] q : QUESTIONS) if (q[7].equals(answers.get(q[0]))) correct++;
        int total = QUESTIONS.length;
        BigDecimal score = BigDecimal.valueOf(correct * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        try (PreparedStatement p = db.prepareStatement("INSERT INTO exam_results VALUES (?,?,?,?,?)")) {
            p.setInt(1, examId); p.setString(2, student); p.setInt(3, correct); p.setInt(4, total);
            p.setBigDecimal(5, buggy ? BigDecimal.valueOf(score.intValue()) : score);   // the bug vs. the fix
            p.executeUpdate();
        }
        return Map.of("examId", examId, "correct", correct, "total", total, "score", score);
    }

    // ---- API -----------------------------------------------------------------------------------
    private void api(HttpExchange ex) throws IOException {
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String path = ex.getRequestURI().getPath();
            if (path.equals("/api/exam/start")) {
                StringBuilder qs = new StringBuilder();
                for (String[] q : QUESTIONS) {
                    if (qs.length() > 0) qs.append(',');
                    qs.append(String.format("{\"id\":\"%s\",\"section\":\"%s\",\"text\":\"%s\"}", q[0], q[1], q[2].replace("\"", "'")));
                }
                send(ex, 200, "application/json", "{\"examId\":" + nextExam.getAndIncrement() + ",\"questions\":[" + qs + "]}");
            } else if (path.equals("/api/exam/submit")) {
                Matcher id = Pattern.compile("\"examId\"\\s*:\\s*(\\d+)").matcher(body);
                Matcher st = Pattern.compile("\"student\"\\s*:\\s*\"(\\w+)\"").matcher(body);
                if (!id.find() || !st.find()) { send(ex, 400, "application/json", "{\"code\":\"BAD_REQUEST\"}"); return; }
                Map<String, String> answers = new HashMap<>();
                Matcher a = Pattern.compile("\"(\\d+)\"\\s*:\\s*\"([A-D])\"").matcher(body);
                while (a.find()) answers.put(a.group(1), a.group(2));
                Map<String, Object> r = grade(Integer.parseInt(id.group(1)), st.group(1), answers);
                send(ex, 200, "application/json", String.format("{\"examId\":%s,\"correct\":%s,\"total\":%s,\"score\":%s}",
                        r.get("examId"), r.get("correct"), r.get("total"), ((BigDecimal) r.get("score")).toPlainString()));
            } else send(ex, 404, "application/json", "{\"code\":\"NOT_FOUND\"}");
        } catch (Exception e) {
            send(ex, 500, "application/json", "{\"code\":\"ERROR\"}");
        }
    }

    // ---- web pages -----------------------------------------------------------------------------
    private void web(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath(), method = ex.getRequestMethod();
            Map<String, String> form = parseForm(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String student = cookie(ex);
            if (path.equals("/") && method.equals("GET")) {
                send(ex, 200, "text/html", page("SAT Practice · Sign in",
                    "<form method='post' action='/login'><input id='username' name='username' placeholder='username'>"
                  + "<input id='password' name='password' type='password' placeholder='password'>"
                  + "<button id='login'>Sign in</button></form>" + (ex.getRequestURI().getQuery() != null ? "<p id='error'>Wrong username or password</p>" : "")));
            } else if (path.equals("/login") && method.equals("POST")) {
                if (STUDENTS.getOrDefault(form.get("username"), "").equals(form.get("password"))) {
                    ex.getResponseHeaders().add("Set-Cookie", "student=" + form.get("username") + "; Path=/");
                    redirect(ex, "/exam");
                } else redirect(ex, "/?error=1");
            } else if (path.equals("/exam") && method.equals("GET") && student != null) {
                StringBuilder html = new StringBuilder("<form method='post' action='/exam'>");
                for (String[] q : QUESTIONS) {
                    html.append("<fieldset id='q").append(q[0]).append("'><legend>").append(q[1]).append(" · ").append(q[2]).append("</legend>");
                    for (int c = 0; c < 4; c++) {
                        String letter = String.valueOf((char) ('A' + c));
                        html.append("<label><input type='radio' name='q").append(q[0]).append("' value='").append(letter).append("'>")
                            .append(letter).append(") ").append(q[3 + c]).append("</label> ");
                    }
                    html.append("</fieldset>");
                }
                send(ex, 200, "text/html", page("Practice exam · " + student, html.append("<button id='submit'>Submit exam</button></form>").toString()));
            } else if (path.equals("/exam") && method.equals("POST") && student != null) {
                Map<String, String> answers = new HashMap<>();
                form.forEach((k, v) -> { if (k.startsWith("q")) answers.put(k.substring(1), v); });
                Map<String, Object> r = grade(nextExam.getAndIncrement(), student, answers);
                send(ex, 200, "text/html", page("Your result",
                    "<p id='correct'>" + r.get("correct") + " / " + r.get("total") + " correct</p>"
                  + "<p id='score'>Score: " + ((BigDecimal) r.get("score")).toPlainString() + "%</p>"));
            } else redirect(ex, "/");
        } catch (SQLException e) {
            send(ex, 500, "text/html", "error");
        }
    }

    private static String page(String title, String body) {
        return "<!doctype html><html><head><title>" + title + "</title></head><body><h1>" + title + "</h1>" + body + "</body></html>";
    }

    private static Map<String, String> parseForm(String raw) {
        Map<String, String> m = new HashMap<>();
        for (String kv : raw.split("&")) {
            String[] p = kv.split("=", 2);
            if (p.length == 2) m.put(URLDecoder.decode(p[0], StandardCharsets.UTF_8), URLDecoder.decode(p[1], StandardCharsets.UTF_8));
        }
        return m;
    }

    private static String cookie(HttpExchange ex) {
        String c = ex.getRequestHeaders().getFirst("Cookie");
        if (c == null) return null;
        Matcher m = Pattern.compile("student=(\\w+)").matcher(c);
        return m.find() ? m.group(1) : null;
    }

    private static void redirect(HttpExchange ex, String to) throws IOException {
        ex.getResponseHeaders().add("Location", to);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }

    /** For the JMeter load test: java -cp ... sat.SatApp 8090 */
    public static void main(String[] args) throws Exception {
        int port = new SatApp(false).start(args.length > 0 ? Integer.parseInt(args[0]) : 8090);
        System.out.println("SAT practice running on http://127.0.0.1:" + port);
    }
}
