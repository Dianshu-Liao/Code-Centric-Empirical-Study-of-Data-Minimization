package com.example;

import android.util.Log;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Compliance-focused Network Logger following Data Minimization guidelines:
 * 1. Suppresses logs in release builds (guarded by BuildConfig.DEBUG / Log.isLoggable).
 * 2. Redacts PII, tokens, and sensitive query parameters from URLs.
 * 3. Sanitizes sensitive HTTP headers (Authorization, Cookie, API Keys).
 * 4. Logs only minimal troubleshooting metadata (Method, Sanitized Path, Status Code, Duration).
 */
public class NetworkLogger {

    private static final String TAG = "NetworkLogger";
    
    // Headers to redact for PII/Credential protection
    private static final Set<String> SENSITIVE_HEADERS = new HashSet<>(Arrays.asList(
            "authorization", "cookie", "set-cookie", "x-api-key", "proxy-authorization"
    ));

    // Sensitive query parameters to redact from URLs
    private static final Set<String> SENSITIVE_QUERY_PARAMS = new HashSet<>(Arrays.asList(
            "key", "token", "auth", "secret", "password", "user_id", "email"
    ));

    public static void logRequest(String method, String urlString, Map<String, String> headers) {
        if (!shouldLog()) {
            return;
        }

        String sanitizedUrl = sanitizeUrl(urlString);
        StringBuilder sb = new StringBuilder();
        sb.append("[HTTP Request] ").append(method).append(" ").append(sanitizedUrl);

        if (headers != null && !headers.isEmpty()) {
            sb.append("\n  Headers:");
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                String headerName = entry.getKey();
                String headerValue = entry.getValue();
                if (headerName != null && SENSITIVE_HEADERS.contains(headerName.toLowerCase())) {
                    sb.append("\n    ").append(headerName).append(": [REDACTED]");
                } else {
                    sb.append("\n    ").append(headerName).append(": ").append(headerValue);
                }
            }
        }

        Log.d(TAG, sb.toString());
    }

    public static void logResponse(String method, String urlString, int statusCode, long durationMs, int bodyLengthBytes) {
        if (!shouldLog()) {
            return;
        }

        String sanitizedUrl = sanitizeUrl(urlString);
        String logMessage = String.format(
                "[HTTP Response] %s %s | Status: %d | Time: %d ms | Size: %d bytes",
                method, sanitizedUrl, statusCode, durationMs, bodyLengthBytes
        );

        Log.d(TAG, logMessage);
    }

    public static void logError(String method, String urlString, Exception e) {
        if (!shouldLog()) {
            return;
        }

        String sanitizedUrl = sanitizeUrl(urlString);
        Log.e(TAG, "[HTTP Error] " + method + " " + sanitizedUrl + " failed: " + e.getClass().getSimpleName());
    }

    /**
     * Checks if logging is enabled (guarded by BuildConfig.DEBUG and log level).
     */
    private static boolean shouldLog() {
        return BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG);
    }

    /**
     * Removes/redacts sensitive query parameters and PII from URL strings.
     */
    public static String sanitizeUrl(String urlString) {
        if (urlString == null || urlString.isEmpty()) {
            return "";
        }
        try {
            URI uri = new URI(urlString);
            String query = uri.getQuery();
            if (query == null || query.isEmpty()) {
                return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() != -1 ? ":" + uri.getPort() : "") + uri.getPath();
            }

            StringBuilder sanitizedQuery = new StringBuilder();
            String[] pairs = query.split("&");
            for (String pair : pairs) {
                int idx = pair.indexOf("=");
                String key = idx > 0 ? pair.substring(0, idx) : pair;
                if (sanitizedQuery.length() > 0) {
                    sanitizedQuery.append("&");
                }
                if (SENSITIVE_QUERY_PARAMS.contains(key.toLowerCase())) {
                    sanitizedQuery.append(key).append("=[REDACTED]");
                } else {
                    sanitizedQuery.append(pair);
                }
            }

            return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() != -1 ? ":" + uri.getPort() : "") + uri.getPath() + "?" + sanitizedQuery.toString();
        } catch (URISyntaxException e) {
            // Fallback if URL parsing fails
            return "[Malformed URL]";
        }
    }
}
