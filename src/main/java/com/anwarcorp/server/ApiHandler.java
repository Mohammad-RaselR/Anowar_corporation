package com.anwarcorp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Serves JSON endpoints for corporate registry metadata, health status, and inquiries.
 */
public final class ApiHandler implements HttpHandler {

    private static final int MAX_BODY_BYTES = 16_384;

    private final InquiryStore inquiryStore;

    public ApiHandler(InquiryStore inquiryStore) {
        this.inquiryStore = inquiryStore;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if ("/api/health".equals(path)) {
            handleHealth(exchange, method);
            return;
        }
        if ("/api/company".equals(path)) {
            handleCompany(exchange, method);
            return;
        }
        if ("/api/inquiries".equals(path)) {
            handleInquiries(exchange, method);
            return;
        }

        SecurityHeaders.sendJson(exchange, 404, "{\"error\":\"Endpoint not found\"}");
    }

    private void handleHealth(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            SecurityHeaders.sendMethodNotAllowed(exchange, "GET, HEAD");
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "ok");
        payload.put("service", "anwar-corporation-web");
        payload.put("company", CorporateData.COMPANY_NAME);
        payload.put("timestamp", Instant.now().toString());
        SecurityHeaders.sendJson(exchange, 200, JsonUtil.toJson(payload));
    }

    private void handleCompany(HttpExchange exchange, String method) throws IOException {
        if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            SecurityHeaders.sendMethodNotAllowed(exchange, "GET, HEAD");
            return;
        }
        SecurityHeaders.sendJson(exchange, 200, CorporateData.toJson());
    }

    private void handleInquiries(HttpExchange exchange, String method) throws IOException {
        if (!"POST".equalsIgnoreCase(method)) {
            SecurityHeaders.sendMethodNotAllowed(exchange, "POST");
            return;
        }

        boolean wantsHtml = prefersHtmlResponse(exchange);
        String body;
        try {
            body = readBoundedUtf8(exchange.getRequestBody(), MAX_BODY_BYTES);
        } catch (PayloadTooLargeException ex) {
            if (wantsHtml) {
                SecurityHeaders.sendHtml(exchange, 413,
                        StaticFileHandler.renderStatusHtml(413, "Submission Too Large",
                                "Please keep your inquiry message concise (under 16 KB)."));
            } else {
                SecurityHeaders.sendJson(exchange, 413, "{\"error\":\"Request payload exceeds limit\"}");
            }
            return;
        }

        Map<String, String> parsed;
        try {
            String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            if (contentType != null && contentType.toLowerCase().contains("application/x-www-form-urlencoded")) {
                parsed = JsonUtil.parseFormUrlEncoded(body);
            } else {
                parsed = JsonUtil.parseFlatObject(body);
            }
        } catch (IllegalArgumentException ex) {
            if (wantsHtml) {
                SecurityHeaders.sendHtml(exchange, 400,
                        StaticFileHandler.renderStatusHtml(400, "Invalid Submission",
                                "The submitted form payload could not be read."));
            } else {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", "Malformed request body");
                SecurityHeaders.sendJson(exchange, 400, JsonUtil.toJson(err));
            }
            return;
        }

        try {
            InquiryStore.InquiryReceipt receipt = inquiryStore.submit(parsed);
            if (wantsHtml) {
                String html = renderConfirmationHtml(receipt);
                SecurityHeaders.sendHtml(exchange, 201, html);
            } else {
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("status", "received");
                res.put("company", CorporateData.COMPANY_NAME);
                res.put("referenceId", receipt.referenceId());
                res.put("receivedAt", receipt.receivedAt());
                SecurityHeaders.sendJson(exchange, 201, JsonUtil.toJson(res));
            }
        } catch (InquiryStore.ValidationException ex) {
            if (wantsHtml) {
                String detail = String.join(" ", ex.getFieldErrors().values());
                SecurityHeaders.sendHtml(exchange, 400,
                        StaticFileHandler.renderStatusHtml(400, "Validation Error", detail));
            } else {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("error", ex.getMessage());
                err.put("fields", ex.getFieldErrors());
                SecurityHeaders.sendJson(exchange, 400, JsonUtil.toJson(err));
            }
        }
    }

    private static boolean prefersHtmlResponse(HttpExchange exchange) {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        String accept = exchange.getRequestHeaders().getFirst("Accept");
        boolean isForm = contentType != null
                && contentType.toLowerCase().contains("application/x-www-form-urlencoded");
        boolean acceptsHtml = accept != null && accept.contains("text/html") && !accept.contains("application/json");
        return isForm && acceptsHtml;
    }

    private static String renderConfirmationHtml(InquiryStore.InquiryReceipt receipt) {
        return """
                <!DOCTYPE html>
                <html lang="en" data-theme="light">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Inquiry Recorded — ANWAR CORPORATION</title>
                  <link rel="icon" href="/favicon.svg" type="image/svg+xml">
                  <link rel="stylesheet" href="/styles.css">
                </head>
                <body>
                  <main class="status-shell">
                    <div class="status-card">
                      <p class="mono-kicker">SUBMISSION RECORDED · %s</p>
                      <h1>Inquiry Received</h1>
                      <p class="status-message">
                        Your correspondence to %s (Reg. No. %s) has been logged at %s.
                      </p>
                      <a class="btn-primary" href="/#/contact">Return to Corporate Portal</a>
                    </div>
                  </main>
                </body>
                </html>
                """.formatted(
                SecurityHeaders.escapeHtml(receipt.referenceId()),
                SecurityHeaders.escapeHtml(CorporateData.COMPANY_NAME),
                SecurityHeaders.escapeHtml(CorporateData.INCORPORATION_NUMBER),
                SecurityHeaders.escapeHtml(receipt.receivedAt())
        );
    }

    private static String readBoundedUtf8(InputStream in, int maxBytes)
            throws IOException, PayloadTooLargeException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(1024);
        byte[] chunk = new byte[2048];
        int total = 0;
        int read;
        while ((read = in.read(chunk)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new PayloadTooLargeException();
            }
            buffer.write(chunk, 0, read);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static final class PayloadTooLargeException extends Exception {
    }
}

