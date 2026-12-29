package casemgmt.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny mock of a "Case Management" API (practice project, invented rules and data).
 * A bank opens a case (for example a recall) for a payment identified by its UETR.
 * Every invalid request must get a 4xx status and a documented error code.
 *
 * buggy = true reproduces the defect: the BICs are not validated before they are used, so a short sender BIC
 * crashes the handler (500 instead of 422 CM003) and an invalid receiver BIC slips through to a later check.
 */
public class CaseApi {

    private static final Pattern UETR = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern BIC = Pattern.compile("[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?");
    private static final Set<String> CASE_TYPES = Set.of("RECALL", "STOP");
    // Payments known to the system (UETR -> sender BIC). Invented test data.
    private static final Map<String, String> PAYMENTS = Map.of(
            "3f2b8c1e-5d4a-4e6b-9c7d-1a2b3c4d5e6f", "BANKUS33XXX",
            "7a9e0b2c-4f1d-4a3e-8b5c-6d7e8f9a0b1c", "BANKGB2L");

    private final boolean buggy;
    private final Map<String, String> openCases = new ConcurrentHashMap<>(); // UETR -> caseId
    private HttpServer server;

    public CaseApi(boolean buggy) { this.buggy = buggy; }

    public int start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/cases", this::handle);
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() { server.stop(0); }

    private void handle(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equals(ex.getRequestMethod())) { send(ex, 405, error("CM000", "Only POST is supported")); return; }
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String uetr = field(body, "uetr"), sender = field(body, "senderBic"),
                   receiver = field(body, "receiverBic"), type = field(body, "caseType");

            if (uetr == null || uetr.isBlank()) { send(ex, 400, error("CM001", "uetr is required")); return; }
            if (!UETR.matcher(uetr).matches()) { send(ex, 400, error("CM002", "uetr must be a UUID v4")); return; }
            if (!buggy) {   // the fix: validate the BICs before using them
                if (sender == null || !BIC.matcher(sender).matches() || receiver == null || !BIC.matcher(receiver).matches()) {
                    send(ex, 422, error("CM003", "senderBic and receiverBic must be valid BICs")); return;
                }
            }
            String senderCountry = sender.substring(4, 6);          // the bug: crashes for a short or missing BIC
            if (!CASE_TYPES.contains(type)) { send(ex, 422, error("CM006", "caseType must be RECALL or STOP")); return; }
            if (!PAYMENTS.containsKey(uetr)) { send(ex, 404, error("CM004", "no payment with this uetr")); return; }
            if (openCases.containsKey(uetr)) { send(ex, 409, error("CM005", "a case is already open for this payment")); return; }
            String caseId = "CASE-" + (openCases.size() + 1);
            openCases.put(uetr, caseId);
            send(ex, 201, "{\"caseId\":\"" + caseId + "\",\"status\":\"OPEN\",\"senderCountry\":\"" + senderCountry + "\"}");
        } catch (RuntimeException e) {
            send(ex, 500, error("CM999", "internal error"));
        }
    }

    private static String field(String json, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static String error(String code, String message) {
        return "{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}";
    }

    private static void send(HttpExchange ex, int status, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }
}
