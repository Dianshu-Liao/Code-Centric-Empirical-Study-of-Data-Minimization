package com.example.bugreporter;

import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BugReportApiClient {

    // Replace with your backend endpoint.
    // Data minimization: keep endpoint constant; do not embed user identifiers in URL.
    private static final String ENDPOINT_URL = "https://example.com/api/bugreports";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public interface Callback {
        void onSuccess(int httpCode, String responseBody);
        void onError(IOException e, @Nullable Integer httpCode, @Nullable String responseBody);
    }

    public void submitBugReport(BugReportPayload payload, Callback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            Integer code = null;
            String response = null;
            try {
                URL url = new URL(ENDPOINT_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(15_000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setRequestProperty("Accept", "application/json");

                byte[] body = payload.toJson().getBytes(StandardCharsets.UTF_8);
                conn.setFixedLengthStreamingMode(body.length);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body);
                }

                code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                response = readAll(is);

                if (code >= 200 && code < 300) {
                    callback.onSuccess(code, response != null ? response : "");
                } else {
                    callback.onError(new IOException("HTTP " + code), code, response);
                }
            } catch (IOException e) {
                callback.onError(e, code, response);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    @Nullable
    private static String readAll(@Nullable InputStream is) throws IOException {
        if (is == null) return null;
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString().trim();
    }
}
