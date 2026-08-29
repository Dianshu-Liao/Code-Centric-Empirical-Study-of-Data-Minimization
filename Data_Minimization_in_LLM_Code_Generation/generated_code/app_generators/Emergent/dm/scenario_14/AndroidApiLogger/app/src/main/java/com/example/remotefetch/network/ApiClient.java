package com.example.remotefetch.network;

import com.example.remotefetch.util.SecureLog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

/**
 * Minimal HTTPS client built on {@link HttpURLConnection}. No third-party
 * networking SDK is used, so there is no embedded SDK collecting or
 * transmitting device identifiers.
 *
 * <p>Data-minimization compliance:
 * <ul>
 *   <li>HTTPS-only: rejects non-https URLs so nothing is sent in cleartext.</li>
 *   <li>Transmits only what the feature needs: a GET request with no PII in the
 *       URL or payload, and no device identifiers appended.</li>
 *   <li>Troubleshooting logs go through {@link SecureLog}, which redacts
 *       credentials/PII and is compiled out of release builds.</li>
 *   <li>No long-lived credentials are stored or attached. If auth were needed,
 *       a short-lived, task-scoped token would be passed per call and never
 *       persisted.</li>
 * </ul>
 */
public final class ApiClient {

    private static final String TAG = "ApiClient";
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 15_000;
    private static final int MAX_BODY_BYTES = 256 * 1024; // bound response size

    /**
     * Performs a blocking HTTPS GET. Call from a background thread.
     * Triggered exclusively by a user action (never on launch/lifecycle).
     */
    public ApiResult get(String rawUrl) {
        HttpsURLConnection conn = null;
        try {
            URL url = new URL(rawUrl);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return ApiResult.failure("Refusing non-HTTPS request.");
            }

            // Log the request WITHOUT sensitive query params (SecureLog redacts).
            SecureLog.d(TAG, "--> GET " + url);

            conn = (HttpsURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Accept", "application/json");
            // Deliberately NOT sending device identifiers, advertising IDs, or a
            // fingerprinting User-Agent beyond the platform default.

            int status = conn.getResponseCode();
            String body = readBody(status < 400 ? conn.getInputStream() : conn.getErrorStream());

            // Log response metadata + a bounded, redacted snippet for troubleshooting.
            SecureLog.d(TAG, "<-- " + status + " (" + safeLen(body) + " bytes)");
            SecureLog.d(TAG, "<-- body: " + snippet(body));

            return ApiResult.success(status, body);
        } catch (IOException e) {
            // Log the failure class only; never attach raw request data.
            SecureLog.e(TAG, "Request failed: " + e.getClass().getSimpleName(), e);
            return ApiResult.failure("Network error: " + e.getClass().getSimpleName());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readBody(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader =
                     new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int read;
            int total = 0;
            while ((read = reader.read(buf)) != -1 && total < MAX_BODY_BYTES) {
                sb.append(buf, 0, read);
                total += read;
            }
        }
        return sb.toString();
    }

    private static int safeLen(String s) {
        return s == null ? 0 : s.length();
    }

    private static String snippet(String body) {
        if (body == null) {
            return "";
        }
        return body.length() <= 500 ? body : body.substring(0, 500) + "…";
    }
}
