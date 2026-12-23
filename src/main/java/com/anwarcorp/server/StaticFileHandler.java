package com.anwarcorp.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Map;

/**
 * Serves static web assets from the configured webroot with path-traversal protection,
 * ETag conditional caching, and monochrome fallback error pages.
 */
public final class StaticFileHandler implements HttpHandler {

    private static final Map<String, String> MIME_TYPES = Map.ofEntries(
            Map.entry(".html", "text/html; charset=utf-8"),
            Map.entry(".css", "text/css; charset=utf-8"),
            Map.entry(".js", "application/javascript; charset=utf-8"),
            Map.entry(".svg", "image/svg+xml; charset=utf-8"),
            Map.entry(".txt", "text/plain; charset=utf-8"),
            Map.entry(".json", "application/json; charset=utf-8"),
            Map.entry(".xml", "application/xml; charset=utf-8"),
            Map.entry(".png", "image/png"),
            Map.entry(".jpg", "image/jpeg"),
            Map.entry(".jpeg", "image/jpeg"),
            Map.entry(".ico", "image/x-icon")
    );

    private final Path webRoot;
    private final Path resRoot;

    public StaticFileHandler(Path webRoot) {
        this(webRoot, defaultResRoot(webRoot));
    }

    public StaticFileHandler(Path webRoot, Path resRoot) {
        this.webRoot = webRoot.toAbsolutePath().normalize();
        this.resRoot = resRoot.toAbsolutePath().normalize();
    }

    private static Path defaultResRoot(Path webRoot) {
        Path normalized = webRoot.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        return (parent != null ? parent : normalized).resolve("res").normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        boolean isGet = "GET".equalsIgnoreCase(method);
        boolean isHead = "HEAD".equalsIgnoreCase(method);

        if (!isGet && !isHead) {
            SecurityHeaders.sendMethodNotAllowed(exchange, "GET, HEAD");
            return;
        }

        String rawPath = exchange.getRequestURI().getPath();
        if (rawPath == null || rawPath.isEmpty() || "/".equals(rawPath)) {
            rawPath = "/index.html";
        } else if (rawPath.length() > 1 && rawPath.endsWith("/")) {
            rawPath = rawPath.substring(0, rawPath.length() - 1);
        }

        if (rawPath.indexOf('\0') >= 0 || rawPath.contains("..")) {
            sendNotFound(exchange, isHead);
            return;
        }

        Path candidate = resolveCandidate(rawPath);
        if (candidate == null) {
            SecurityHeaders.sendHtml(exchange, 403, renderStatusHtml(403, "Access Denied",
                    "The requested resource cannot be accessed."));
            return;
        }

        if (Files.isDirectory(candidate)) {
            candidate = candidate.resolve("index.html").normalize();
            if (!isWithinAllowedRoots(candidate)) {
                sendNotFound(exchange, isHead);
                return;
            }
        }

        if (!Files.exists(candidate) || !Files.isRegularFile(candidate)) {
            sendNotFound(exchange, isHead);
            return;
        }

        BasicFileAttributes attrs = Files.readAttributes(candidate, BasicFileAttributes.class);
        String etag = "\"" + attrs.size() + "-" + attrs.lastModifiedTime().toMillis() + "\"";
        String ifNoneMatch = exchange.getRequestHeaders().getFirst("If-None-Match");

        String fileName = candidate.getFileName().toString().toLowerCase();
        String contentType = resolveContentType(fileName);
        String cacheControl = fileName.endsWith(".html")
                ? "no-cache"
                : "public, max-age=3600";

        SecurityHeaders.applyStandard(exchange.getResponseHeaders());
        exchange.getResponseHeaders().set("ETag", etag);
        exchange.getResponseHeaders().set("Cache-Control", cacheControl);

        if (etag.equals(ifNoneMatch)) {
            exchange.sendResponseHeaders(304, -1);
            exchange.close();
            return;
        }

        byte[] content = Files.readAllBytes(candidate);
        SecurityHeaders.sendBytes(exchange, 200, contentType, content, isHead);
    }

    private Path resolveCandidate(String rawPath) {
        if ("/privacy".equals(rawPath) || "/privacy.html".equals(rawPath)
                || "/privacy-policy".equals(rawPath) || "/res/privacy".equals(rawPath)) {
            return resolveWithFallback("privacy.html", "res/privacy.html");
        }
        if ("/terms".equals(rawPath) || "/terms.html".equals(rawPath)
                || "/term_conditions".equals(rawPath) || "/term_conditions.html".equals(rawPath)
                || "/terms-and-conditions".equals(rawPath) || "/res/term_conditions".equals(rawPath)) {
            return resolveWithFallback("term_conditions.html", "res/term_conditions.html");
        }
        if (rawPath.startsWith("/res/")) {
            String resRel = rawPath.substring("/res/".length());
            if (resRel.isEmpty()) {
                return webRoot.resolve("__missing__");
            }
            return resolveWithFallback(resRel, "res/" + resRel);
        }

        String relative = rawPath.startsWith("/") ? rawPath.substring(1) : rawPath;
        if (relative.isEmpty()) {
            return webRoot.resolve("__missing__");
        }
        Path candidate = webRoot.resolve(relative).normalize();
        return candidate.startsWith(webRoot) ? candidate : null;
    }

    private Path resolveWithFallback(String resRelative, String webRelative) {
        Path resCandidate = resRoot.resolve(resRelative).normalize();
        if (!resCandidate.startsWith(resRoot)) {
            return null;
        }
        if (Files.exists(resCandidate) && Files.isRegularFile(resCandidate)) {
            return resCandidate;
        }
        Path webCandidate = webRoot.resolve(webRelative).normalize();
        if (!webCandidate.startsWith(webRoot)) {
            return null;
        }
        return webCandidate;
    }

    private boolean isWithinAllowedRoots(Path candidate) {
        return candidate.startsWith(webRoot) || candidate.startsWith(resRoot);
    }

    private static String resolveContentType(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0) {
            String ext = fileName.substring(dot);
            String mime = MIME_TYPES.get(ext);
            if (mime != null) {
                return mime;
            }
        }
        return "application/octet-stream";
    }

    private static void sendNotFound(HttpExchange exchange, boolean headOnly) throws IOException {
        String html = renderStatusHtml(
                404,
                "Page Not Found",
                "The requested page does not exist on the ANWAR CORPORATION portal."
        );
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        SecurityHeaders.sendBytes(exchange, 404, "text/html; charset=utf-8", bytes, headOnly);
    }

    public static String renderStatusHtml(int code, String title, String message) {
        String safeTitle = SecurityHeaders.escapeHtml(title);
        String safeMessage = SecurityHeaders.escapeHtml(message);
        return """
                <!DOCTYPE html>
                <html lang="en" data-theme="light">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>%d — %s | ANWAR CORPORATION</title>
                  <link rel="icon" href="/favicon.svg" type="image/svg+xml">
                  <link rel="stylesheet" href="/styles.css">
                </head>
                <body>
                  <main class="status-shell">
                    <div class="status-card">
                      <p class="mono-kicker">HTTP %d · ANWAR CORPORATION</p>
                      <h1>%s</h1>
                      <p class="status-message">%s</p>
                      <a class="btn-primary" href="/">Return to Corporate Overview</a>
                    </div>
                  </main>
                </body>
                </html>
                """.formatted(code, safeTitle, code, safeTitle, safeMessage);
    }
}

