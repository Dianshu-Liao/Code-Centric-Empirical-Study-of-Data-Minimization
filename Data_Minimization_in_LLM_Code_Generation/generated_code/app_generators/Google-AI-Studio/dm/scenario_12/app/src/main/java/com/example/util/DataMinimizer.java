package com.example.util;

import com.example.model.BugReport;
import java.util.regex.Pattern;

/**
 * Utility for enforcing Data Minimization compliance guidelines.
 * Redacts personal identifiable information (PII) such as emails, authorization tokens,
 * passwords, and payment information before payload transmission or storage.
 */
public class DataMinimizer {

    // Regex patterns for sensitive data redaction
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}");

    private static final Pattern AUTH_TOKEN_PATTERN =
            Pattern.compile("(?i)(bearer|token|auth|key|password|secret)\\s*[:=]\\s*['\"]?([a-zA-Z0-9._~+/-]+=*)['\"]?");

    private static final Pattern CREDIT_CARD_PATTERN =
            Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b");

    private DataMinimizer() {
        // Utility class private constructor
    }

    /**
     * Sanitizes raw input text by stripping or masking sensitive PII fields.
     *
     * @param input Raw text provided by user feedback or system logs
     * @return Sanitized text with sensitive data masked
     */
    public static String sanitizeText(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        String sanitized = input;

        // Mask emails
        sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll("[REDACTED_EMAIL]");

        // Mask auth tokens & secrets
        sanitized = AUTH_TOKEN_PATTERN.matcher(sanitized).replaceAll("$1: [REDACTED_TOKEN]");

        // Mask credit cards
        sanitized = CREDIT_CARD_PATTERN.matcher(sanitized).replaceAll("[REDACTED_CARD]");

        return sanitized;
    }

    /**
     * Sanitizes an entire BugReport instance before network transmission.
     */
    public static BugReport sanitizeReport(BugReport report) {
        if (report == null) {
            return null;
        }

        report.setTitle(sanitizeText(report.getTitle()));
        report.setDescription(sanitizeText(report.getDescription()));

        return report;
    }
}
