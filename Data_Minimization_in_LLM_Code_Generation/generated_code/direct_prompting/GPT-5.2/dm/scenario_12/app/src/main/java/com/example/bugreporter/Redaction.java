package com.example.bugreporter;

import java.util.regex.Pattern;

public final class Redaction {

    private Redaction() {}

    // Lightweight redaction to reduce accidental PII leakage in free-text.
    private static final Pattern EMAIL = Pattern.compile(
            "\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b",
            Pattern.CASE_INSENSITIVE
    );

    // Very rough phone-like pattern; intentionally conservative.
    private static final Pattern PHONE = Pattern.compile(
            "(?<!\\d)(\\+?\\d[\\d\\s().-]{7,}\\d)(?!\\d)"
    );

    public static String redact(String input) {
        if (input == null || input.isEmpty()) return "";
        String out = EMAIL.matcher(input).replaceAll("[REDACTED_EMAIL]");
        out = PHONE.matcher(out).replaceAll("[REDACTED_PHONE]");
        return out;
    }
}
