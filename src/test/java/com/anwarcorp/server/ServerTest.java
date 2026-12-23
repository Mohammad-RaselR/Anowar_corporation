package com.anwarcorp.server;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;

/**
 * Self-contained integration and unit test suite for the ANWAR CORPORATION Java web server.
 */
public final class ServerTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testJsonUtil();
        testLiveServer();
        System.out.printf("ALL %d TESTS PASSED%n", passed);
    }

    private static void testJsonUtil() {
        String raw = "{\"name\":\"Anwar \\\"Corp\\\"\",\"note\":\"line1\\nline2\",\"code\":\"\\u0041\"}";
        Map<String, String> parsed = JsonUtil.parseFlatObject(raw);
        assertEquals("Anwar \"Corp\"", parsed.get("name"), "JSON quote unescape");
        assertEquals("line1\nline2", parsed.get("note"), "JSON newline unescape");
        assertEquals("A", parsed.get("code"), "JSON unicode unescape");

        boolean rejected = false;
        try {
            JsonUtil.parseFlatObject("{\"a\":\"b\"} trailing");
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        assertTrue(rejected, "Malformed trailing JSON should throw IllegalArgumentException");
        passed++;
    }

    private static void testLiveServer() throws Exception {
        Path tempData = Files.createTempDirectory("anwar_corp_test_data_");
        Path webRoot = Path.of("public").toAbsolutePath().normalize();

        try (Main.RunningServer server = Main.startServer("127.0.0.1", 0, webRoot, tempData)) {
            String baseUrl = "http://127.0.0.1:" + server.port();
            HttpClient client = HttpClient.newBuilder().build();

            // 1. Landing page HTML verification
            HttpResponse<String> home = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, home.statusCode(), "GET / status");
            assertTrue(home.body().contains("ANWAR CORPORATION"), "HTML contains company name");
            assertTrue(home.body().contains("731902581"), "HTML contains Registration ID 731902581");
            assertTrue(home.body().contains("C-174802/2019"), "HTML contains RJSC number");
            assertTrue(home.body().contains("Issue No. 169856"), "HTML contains issue number");
            assertTrue(home.body().contains("20/08/2019"), "HTML contains issue date");
            assertTrue(home.body().contains("Ka 61/6 Nodda Dhaka, 1212 Bangladesh"), "HTML contains address");
            assertTrue(home.body().contains("hero-band"), "HTML renders corporate hero layout");
            assertTrue(home.body().contains("charter-card"), "HTML includes statutory charter summary card");
            assertTrue(home.body().contains("certificate-frame"), "HTML includes Certificate of Incorporation extract");
            assertTrue(home.body().contains("res/privacy.html"), "HTML links to Privacy Policy");
            assertTrue(home.body().contains("res/term_conditions.html"), "HTML links to Terms & Conditions");
            assertTrue(!home.body().toLowerCase().contains("notion"), "HTML does not reference Notion design");
            assertTrue(!home.body().toLowerCase().contains("duns"), "HTML must not mention DUNS");
            assertTrue(!home.body().toLowerCase().contains("d-u-n-s"), "HTML must not mention D-U-N-S");
            assertTrue(!home.body().toLowerCase().contains("trading"), "HTML must not position as trading");
            assertTrue(home.headers().firstValue("X-Content-Type-Options").orElse("").equals("nosniff"),
                    "nosniff header present");
            assertTrue(home.headers().firstValue("X-Frame-Options").orElse("").equals("DENY"),
                    "X-Frame-Options header present");
            assertTrue(home.headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'self'"),
                    "CSP header present");
            passed++;

            // 2. Static CSS + ETag 304 caching
            HttpResponse<String> css = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/styles.css")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, css.statusCode(), "GET /styles.css status");
            String etag = css.headers().firstValue("ETag").orElse("");
            assertTrue(!etag.isBlank(), "ETag header present on static asset");

            HttpResponse<Void> cssNotModified = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/styles.css"))
                            .header("If-None-Match", etag)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.discarding()
            );
            assertEquals(304, cssNotModified.statusCode(), "Conditional GET returns 304");
            passed++;

            // 3. HEAD request & Path traversal defense
            HttpResponse<Void> headHome = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/"))
                            .method("HEAD", HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.discarding()
            );
            assertEquals(200, headHome.statusCode(), "HEAD / returns 200");

            HttpResponse<String> traversal = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/../README.md")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertTrue(traversal.statusCode() == 404 || traversal.statusCode() == 403,
                    "Path traversal must be blocked");
            passed++;

            // 4. Health & Company JSON APIs
            HttpResponse<String> health = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, health.statusCode(), "GET /api/health returns 200");
            assertTrue(health.body().contains("\"status\":\"ok\""), "Health JSON has status ok");

            HttpResponse<String> company = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/company")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, company.statusCode(), "GET /api/company returns 200");
            assertTrue(company.body().contains("\"registrationId\":\"731902581\""), "Company JSON ID matches");
            assertTrue(company.body().contains("\"incorporationNumber\":\"C-174802/2019\""),
                    "Company JSON incorporation number matches");
            assertTrue(!company.body().toLowerCase().contains("duns"), "Company JSON must not mention DUNS");
            passed++;

            // 5. Validation failure on POST /api/inquiries
            HttpResponse<String> badInquiry = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/inquiries"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"A\",\"email\":\"bad\",\"subject\":\"x\",\"message\":\"short\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(400, badInquiry.statusCode(), "Invalid inquiry returns 400");
            assertTrue(badInquiry.body().contains("\"fields\""), "Validation response includes field errors");
            passed++;

            // 6. Valid JSON inquiry creation & persistence
            String validPayload = JsonUtil.toJson(Map.of(
                    "name", "Nadia Rahman",
                    "organization", "Dhaka Systems Ltd",
                    "email", "nadia@example.com",
                    "subject", "Enterprise Portal Architecture",
                    "message", "Requesting an introductory consultation regarding internal software systems."
            ));
            HttpResponse<String> created = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/inquiries"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(validPayload))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(201, created.statusCode(), "Valid JSON inquiry returns 201");
            assertTrue(created.body().contains("\"status\":\"received\""), "Receipt confirms received");
            assertTrue(created.body().contains("\"referenceId\":\"AC-"), "Receipt contains AC reference ID");

            Path ledger = tempData.resolve("inquiries.jsonl");
            assertTrue(Files.exists(ledger), "Inquiry ledger file created");
            String stored = Files.readString(ledger, StandardCharsets.UTF_8);
            assertTrue(stored.contains("nadia@example.com"), "Inquiry persisted to JSONL");
            passed++;

            // 7. Progressive HTML form submit & 405 Method Not Allowed
            HttpResponse<String> formSubmit = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/inquiries"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .header("Accept", "text/html")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "name=Karim+Ahmed&organization=Civic+Works&email=karim%40example.com&subject=Compliance+Pack&message=Please+share+your+onboarding+documentation+schedule."))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(201, formSubmit.statusCode(), "Form submit returns 201 HTML confirmation");
            assertTrue(formSubmit.body().contains("Inquiry Received"), "Confirmation HTML rendered");

            HttpResponse<String> methodNotAllowed = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/company")).DELETE().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(405, methodNotAllowed.statusCode(), "DELETE /api/company returns 405");
            passed++;

            // 8. OpsTrack Privacy Policy & Terms & Conditions routes (including aliases and trailing slashes)
            for (String privacyPath : new String[]{
                    "/res/privacy.html", "/res/privacy.html/", "/res/privacy",
                    "/privacy.html", "/privacy", "/privacy/", "/privacy-policy"
            }) {
                HttpResponse<String> privacyRes = client.send(
                        HttpRequest.newBuilder(URI.create(baseUrl + privacyPath)).GET().build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
                );
                assertEquals(200, privacyRes.statusCode(), "GET " + privacyPath + " returns 200");
                assertTrue(privacyRes.body().contains("OpsTrack"), privacyPath + " mentions OpsTrack");
                assertTrue(privacyRes.body().contains("ANWAR CORPORATION"), privacyPath + " mentions ANWAR CORPORATION");
                assertTrue(privacyRes.body().contains("riadahmedoff@gmail.com"), privacyPath + " mentions contact email");
                assertTrue(privacyRes.body().contains("2026-12-23"), privacyPath + " includes effective date");
                assertTrue(privacyRes.body().contains("Privacy Policy"), privacyPath + " includes heading");
            }

            for (String termsPath : new String[]{
                    "/res/term_conditions.html", "/res/term_conditions.html/", "/res/term_conditions",
                    "/term_conditions.html", "/term_conditions", "/terms.html", "/terms", "/terms/", "/terms-and-conditions"
            }) {
                HttpResponse<String> termsRes = client.send(
                        HttpRequest.newBuilder(URI.create(baseUrl + termsPath)).GET().build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
                );
                assertEquals(200, termsRes.statusCode(), "GET " + termsPath + " returns 200");
                assertTrue(termsRes.body().contains("OpsTrack"), termsPath + " mentions OpsTrack");
                assertTrue(termsRes.body().contains("ANWAR CORPORATION"), termsPath + " mentions ANWAR CORPORATION");
                assertTrue(termsRes.body().contains("riadahmedoff@gmail.com"), termsPath + " mentions contact email");
                assertTrue(termsRes.body().contains("2026-12-23"), termsPath + " includes effective date");
                assertTrue(termsRes.body().contains("DSA Compliance"), termsPath + " includes DSA section");
            }

            assertTrue(Files.exists(webRoot.resolve("res/privacy.html")), "public/res/privacy.html exists");
            assertTrue(Files.exists(webRoot.resolve("res/term_conditions.html")), "public/res/term_conditions.html exists");
            assertTrue(Files.exists(webRoot.resolve("privacy.html")), "public/privacy.html exists");
            assertTrue(Files.exists(webRoot.resolve("term_conditions.html")), "public/term_conditions.html exists");

            HttpResponse<String> resTraversal = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/res/../README.md")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertTrue(resTraversal.statusCode() == 404 || resTraversal.statusCode() == 403,
                    "Path traversal under /res/ must be blocked");
            passed++;
        } finally {
            deleteRecursively(tempData);
        }
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        }
    }

    private static void assertEquals(Object expected, Object actual, String label) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(label + " — expected: <" + expected + "> but got: <" + actual + ">");
        }
    }

    private static void assertTrue(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + label);
        }
    }
}

