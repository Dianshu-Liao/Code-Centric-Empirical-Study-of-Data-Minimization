package com.example.bugreporter.network;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.bugreporter.model.BugReport;

/**
 * Lightweight networking layer that POSTs a {@link BugReport} as JSON to the backend API.
 * Uses {@link HttpURLConnection} on a background thread to avoid extra dependencies.
 */
public class BugReportService {

    /**
     * Callback delivered on the main thread.
     */
    public interface Callback {
        void onResult(SubmissionResult result);
    }

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 20_000;

    private final String endpoint;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public BugReportService(String endpoint) {
        this.endpoint = endpoint;
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void submit(final BugReport report, final Callback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final SubmissionResult result = performSubmit(report);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onResult(result);
                    }
                });
            }
        });
    }

    private SubmissionResult performSubmit(BugReport report) {
        HttpURLConnection connection = null;
        try {
            String payload = report.toJson().toString();

            URL url = new URL(endpoint);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");

            byte[] body = payload.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream os = connection.getOutputStream()) {
                os.write(body);
                os.flush();
            }

            int status = connection.getResponseCode();
            String responseBody = readStream(status >= 200 && status < 400
                    ? connection.getInputStream()
                    : connection.getErrorStream());

            if (status >= 200 && status < 300) {
                return SubmissionResult.success(status, "Bug report submitted successfully.");
            }
            return SubmissionResult.failure(status,
                    "Server rejected the report (HTTP " + status + "). " + responseBody);

        } catch (Exception e) {
            return SubmissionResult.failure(-1, "Network error: " + e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readStream(InputStream stream) {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } catch (Exception ignored) {
            // Best effort only.
        }
        return sb.toString();
    }

    public void shutdown() {
        executor.shutdown();
    }
}
