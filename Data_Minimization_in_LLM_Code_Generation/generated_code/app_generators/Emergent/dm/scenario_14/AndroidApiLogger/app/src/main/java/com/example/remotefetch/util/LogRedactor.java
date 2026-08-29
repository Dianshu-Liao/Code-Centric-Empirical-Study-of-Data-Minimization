package com.example.remotefetch.util;

import java.util.regex.Pattern;

/**
 * Removes PII, credentials, and identifiers from strings before they are logged
 * or otherwise surfaced.
 *
 * <p>Data-minimization compliance:
 * <ul>
 *   <li>Redacts sensitive query parameters (token, key, apikey, access_token,
 *       password, secret, sig, signature) from URLs before logging.</li>
 *   <li>Redacts Authorization / Bearer values from header dumps.</li>
 *   <li>Redacts email addresses.</li>
 * </ul>
 * This is a defence-in-depth measure; the app also avoids constructing log
 * messages from raw credentials in the first place.
 */
public final class LogRedactor {

    private static final String MASK = "***REDACTED***";

    // Sensitive URL/query params: name=value  -> name=***REDACTED***
    private static final Pattern SENSITIVE_PARAM = Pattern.compile(
            "(?i)\\b(token|access_token|refresh_token|apikey|api_key|key|password|passwd|pwd|secret|sig|signature|auth)=([^&\\s]+)");

    // Authorization headers (e.g. "Authorization: Bearer abc.def.ghi")
    private static final Pattern AUTH_HEADER = Pattern.compile(
            "(?i)(authorization\\s*[:=]\\s*)(bearer\\s+)?\\S+");

    private static final Pattern BEARER = Pattern.compile(
            "(?i)\\bbearer\\s+[A-Za-z0-9\\-._~+/]+=*");

    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");

    private LogRedactor() { }

    public static String redact(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String out = input;
        out = SENSITIVE_PARAM.matcher(out).replaceAll("$1=" + MASK);
        out = AUTH_HEADER.matcher(out).replaceAll("$1" + MASK);
        out = BEARER.matcher(out).replaceAll(MASK);
        out = EMAIL.matcher(out).replaceAll(MASK);
        return out;
    }
}
