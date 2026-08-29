package com.secureapp.session;

import com.secureapp.util.Logger;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Issues and refreshes short-lived session tokens.
 *
 * Transmits only the minimum required payload — no PII bundled in requests.
 * Tokens are scoped to a single session and expire server-side.
 */
public class TokenProvider {

    private static final String TOKEN_ENDPOINT = "https://api.example.com/auth/token";
    private static final String REFRESH_ENDPOINT = "https://api.example.com/auth/refresh";
    private static final int TOKEN_TTL_MS = 900_000;  // 15 minutes
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    /**
     * Obtain a new access + refresh token pair from the remote auth server.
     *
     * @param username     Sanitised username (no PII in log/URL)
     * @param credentialProof A one-time proof (not the raw password)
     * @return TokenPair or null on failure
     */
    public TokenPair obtainTokens(String username, String credentialProof) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("username", username);
            payload.put("proof", credentialProof);
            payload.put("client_id", "secure-app-android");

            JSONObject response = postJson(TOKEN_ENDPOINT, payload);
            if (response == null) return null;

            String accessToken = response.getString("access_token");
            String refreshToken = response.getString("refresh_token");
            long issuedAt = System.currentTimeMillis();

            return new TokenPair(accessToken, refreshToken, issuedAt);
        } catch (Exception e) {
            Logger.error("Token acquisition failed", e);
            return null;
        }
    }

    /**
     * Refresh an expired access token using the refresh token.
     *
     * @param refreshToken The stored refresh token
     * @return New TokenPair or null if the refresh token is also expired/revoked
     */
    public TokenPair refreshTokens(String refreshToken) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("refresh_token", refreshToken);

            JSONObject response = postJson(REFRESH_ENDPOINT, payload);
            if (response == null) return null;

            String newAccessToken = response.getString("access_token");
            String newRefreshToken = response.optString("refresh_token", refreshToken);
            long issuedAt = System.currentTimeMillis();

            return new TokenPair(newAccessToken, newRefreshToken, issuedAt);
        } catch (Exception e) {
            Logger.error("Token refresh failed", e);
            return null;
        }
    }

    public int getTokenTtlMs() {
        return TOKEN_TTL_MS;
    }

    // --- Internal ---

    private JSONObject postJson(String endpoint, JSONObject body) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);

            byte[] bodyBytes = body.toString().getBytes(StandardCharsets.UTF_8);

            // Redact payload in debug logging
            Logger.debug("POST " + endpoint + " (body redacted, length=" + bodyBytes.length + ")");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
                os.flush();
            }

            int status = conn.getResponseCode();
            if (status != 200) {
                Logger.warn("Token endpoint returned HTTP " + status);
                return null;
            }

            String responseBody = new String(
                    conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            // Redact token values from logs
            Logger.debug("Token response received (redacted)");

            return new JSONObject(responseBody);

        } catch (Exception e) {
            Logger.error("HTTP request failed", e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // --- Value class ---

    public static class TokenPair {
        public final String accessToken;
        public final String refreshToken;
        public final long issuedAtMs;

        public TokenPair(String accessToken, String refreshToken, long issuedAtMs) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.issuedAtMs = issuedAtMs;
        }
    }
}
