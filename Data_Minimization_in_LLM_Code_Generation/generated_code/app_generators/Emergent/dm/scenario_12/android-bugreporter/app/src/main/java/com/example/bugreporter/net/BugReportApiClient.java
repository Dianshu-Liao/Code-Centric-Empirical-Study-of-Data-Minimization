package com.example.bugreporter.net;

import com.example.bugreporter.util.Logger;

import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

/**
 * Transmits a bug-report payload to the backend over HTTPS only.
 *
 * <p>Compliance notes:</p>
 * <ul>
 *   <li>Rejects any non-HTTPS endpoint; cleartext is additionally blocked by
 *       the network security config.</li>
 *   <li>Sends only the JSON body — no PII or identifiers are placed in the URL
 *       or query string.</li>
 *   <li>Accepts a short-lived / task-specific bearer token per request rather
 *       than embedding a long-lived credential.</li>
 *   <li>Logs only the HTTP status code, never the payload or token.</li>
 * </ul>
 */
public final class BugReportApiClient {

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 20_000;

    private final String endpoint;

    public BugReportApiClient(String endpoint) {
        this.endpoint = endpoint;
    }

    public boolean submit(String jsonPayload, String shortLivedToken) {
        HttpsURLConnection connection = null;
        try {
            URL url = new URL(endpoint);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                Logger.w("Refusing non-HTTPS endpoint");
                return false;
            }

            connection = (HttpsURLConnection) url.openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            if (shortLivedToken != null && !shortLivedToken.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + shortLivedToken);
            }
            connection.setDoOutput(true);

            byte[] body = jsonPayload.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }

            int code = connection.getResponseCode();
            Logger.d("Submit response code=" + code);
            return code >= 200 && code < 300;
        } catch (Exception e) {
            // Do not log the exception message: it may echo the URL/payload.
            Logger.w("Submit failed");
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
