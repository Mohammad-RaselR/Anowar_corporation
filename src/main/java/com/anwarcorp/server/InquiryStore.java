package com.anwarcorp.server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validates and persists corporate inquiry submissions to JSON Lines storage.
 */
public final class InquiryStore {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,63}$");
    private static final DateTimeFormatter ID_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final Path ledgerFile;
    private final SecureRandom random = new SecureRandom();
    private final Object writeLock = new Object();

    public InquiryStore(Path dataDir) {
        this.ledgerFile = dataDir.toAbsolutePath().normalize().resolve("inquiries.jsonl");
    }

    public InquiryReceipt submit(Map<String, String> input) throws ValidationException, IOException {
        Map<String, String> errors = new LinkedHashMap<>();

        String name = sanitizeSingleLine(input.get("name"));
        String organization = sanitizeSingleLine(input.get("organization"));
        String email = sanitizeSingleLine(input.get("email"));
        String subject = sanitizeSingleLine(input.get("subject"));
        String message = sanitizeMultiLine(input.get("message"));

        if (name.length() < 2 || name.length() > 120) {
            errors.put("name", "Full name must be between 2 and 120 characters.");
        }
        if (organization.length() > 160) {
            errors.put("organization", "Organization name must not exceed 160 characters.");
        }
        if (email.length() > 160 || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "Enter a valid business or personal email address.");
        }
        if (subject.length() < 2 || subject.length() > 160) {
            errors.put("subject", "Subject must be between 2 and 160 characters.");
        }
        if (message.length() < 10 || message.length() > 2000) {
            errors.put("message", "Message must be between 10 and 2000 characters.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Please review the highlighted fields.", errors);
        }

        Instant now = Instant.now();
        String referenceId = generateReferenceId(now);
        String timestamp = now.toString();

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("referenceId", referenceId);
        record.put("receivedAt", timestamp);
        record.put("name", name);
        record.put("organization", organization);
        record.put("email", email);
        record.put("subject", subject);
        record.put("message", message);

        String line = JsonUtil.toJson(record) + System.lineSeparator();
        synchronized (writeLock) {
            Path parent = ledgerFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(
                    ledgerFile,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND
            );
        }

        return new InquiryReceipt(referenceId, timestamp);
    }

    private String generateReferenceId(Instant now) {
        String datePart = ID_DATE_FORMAT.format(now);
        int code = random.nextInt(0x1000000);
        return String.format("AC-%s-%06X", datePart, code);
    }

    private static String sanitizeSingleLine(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\r' || c == '\n' || c == '\t') {
                sb.append(' ');
            } else if (c >= 0x20 && c != 0x7F) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    private static String sanitizeMultiLine(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\r') {
                continue;
            }
            if (c == '\n' || c == '\t' || (c >= 0x20 && c != 0x7F)) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    public record InquiryReceipt(String referenceId, String receivedAt) {
    }

    public static final class ValidationException extends Exception {
        private final Map<String, String> fieldErrors;

        public ValidationException(String message, Map<String, String> fieldErrors) {
            super(message);
            this.fieldErrors = Map.copyOf(fieldErrors);
        }

        public Map<String, String> getFieldErrors() {
            return fieldErrors;
        }
    }
}

