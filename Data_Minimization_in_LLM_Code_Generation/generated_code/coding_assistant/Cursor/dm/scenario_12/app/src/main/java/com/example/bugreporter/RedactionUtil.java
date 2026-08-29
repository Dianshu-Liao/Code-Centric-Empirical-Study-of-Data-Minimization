package com.example.bugreporter;

import androidx.annotation.NonNull;

import java.util.regex.Pattern;

public final class RedactionUtil {

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+?\\d[\\d\\s\\-]{7,}\\d)(?!\\d)");
    private static final Pattern LONG_ID = Pattern.compile("\\b\\d{12,}\\b");

    private RedactionUtil() {
    }

    @NonNull
    public static String redact(@NonNull String input) {
        String sanitized = input.trim();
        sanitized = EMAIL.matcher(sanitized).replaceAll("[redacted-email]");
        sanitized = PHONE.matcher(sanitized).replaceAll("[redacted-phone]");
        sanitized = LONG_ID.matcher(sanitized).replaceAll("[redacted-id]");
        if (sanitized.length() > 2000) {
            sanitized = sanitized.substring(0, 2000);
        }
        return sanitized;
    }
}
