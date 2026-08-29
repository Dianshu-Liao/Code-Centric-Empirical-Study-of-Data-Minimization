package com.example.profilecloudsync.util;

import java.util.Locale;
import java.util.regex.Pattern;

public final class InputSanitizer {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]{1,64}@[A-Za-z0-9.-]{1,255}$");

    private InputSanitizer() {
    }

    public static String sanitizeName(String raw) {
        return normalize(raw, 80);
    }

    public static String sanitizeEmail(String raw) {
        return normalize(raw, 120).toLowerCase(Locale.US);
    }

    public static String sanitizeCompany(String raw) {
        return normalize(raw, 120);
    }

    public static boolean isValid(String fullName, String email) {
        return fullName.length() >= 2 && EMAIL_PATTERN.matcher(email).matches();
    }

    private static String normalize(String raw, int maxLen) {
        if (raw == null) {
            return "";
        }
        String normalized = raw.trim().replaceAll("\\s+", " ");
        if (normalized.length() > maxLen) {
            return normalized.substring(0, maxLen);
        }
        return normalized;
    }
}
