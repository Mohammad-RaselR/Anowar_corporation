package com.anwarcorp.server;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Shared HTTP response utilities and production security headers.
 */
public final class SecurityHeaders {

    private static final String CSP_POLICY =
            "default-src 'self'; "
            + "script-src 'self'; "
            + "style-src 'self'; "
            + "img-src 'self' data:; "
            + "font-src 'self'; "
            + "connect-src 'self'; "
            + "object-src 'none'; "
            + "base-uri 'self'; "
            + "frame-ancestors 'none'; "
            + "form-action 'self'";

    private SecurityHeaders() {
    }

    public static void applyStandard(Headers headers) {
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "strict-origin-when-cross-origin");
        headers.set("Permissions-Policy", "geolocation=(), microphone=(), camera=()");
        headers.set("Cross-Origin-Opener-Policy", "same-origin");
        headers.set("Content-Security-Policy", CSP_POLICY);
    }

    public static void sendBytes(
            HttpExchange exchange,
            int statusCode,
            String contentType,
            byte[] payload,
            boolean headOnly
    ) throws IOException {
        applyStandard(exchange.getResponseHeaders());
        exchange.getResponseHeaders().set("Content-Type", contentType);
        if (headOnly) {
            exchange.sendResponseHeaders(statusCode, -1);
            exchange.close();
            return;
        }
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }

    public static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        boolean isHead = "HEAD".equalsIgnoreCase(exchange.getRequestMethod());
        sendBytes(exchange, statusCode, "application/json; charset=utf-8", bytes, isHead);
    }

    public static void sendHtml(HttpExchange exchange, int statusCode, String html) throws IOException {
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        boolean isHead = "HEAD".equalsIgnoreCase(exchange.getRequestMethod());
        sendBytes(exchange, statusCode, "text/html; charset=utf-8", bytes, isHead);
    }

    public static void sendMethodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}

