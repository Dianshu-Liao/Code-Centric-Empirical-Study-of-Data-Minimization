package com.example.tokencaller;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

public final class ApiClient {

    private ApiClient() {}

    // Demo endpoint that returns JSON. Replace with your real service.
    // Data minimization: only send Authorization header; no extra identifiers or PII.
    private static final String ENDPOINT = "https://httpbin.org/bearer";

    public static final class ApiResult {
        public final boolean success;
        public final int httpCode;
        public final String bodySnippet;
        public final String errorMessage;

        ApiResult(boolean success, int httpCode, String bodySnippet, String errorMessage) {
            this.success = success;
            this.httpCode = httpCode;
            this.bodySnippet = bodySnippet;
            this.errorMessage = errorMessage;
        }
    }

    public static ApiResult callProtectedEndpoint(String token) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(ENDPOINT);
            conn = (HttpURLConnection) url.openConnection();
            if (conn instanceof HttpsURLConnection) {
                // Default TLS settings; no custom trust managers.
            }
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(10_000);

            // Only required header for auth.
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String body = readAll(is);

            // Avoid returning full body; bound output size.
            String snippet = body == null ? "" : body.substring(0, Math.min(body.length(), 300));

            return new ApiResult(code >= 200 && code < 300, code, snippet, code >= 200 && code < 300 ? "" : "HTTP error");
        } catch (Exception e) {
            return new ApiResult(false, -1, "", "Network error");
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                // Bound memory usage.
                if (sb.length() > 10_000) break;
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
