package com.example.bugreporter;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BugReportApiClient {

    public interface Callback {
        void onSuccess(String responseBody);

        void onError(String message);
    }

    private static final String API_ENDPOINT = "https://example.com/api/bug-reports";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public void submitReport(BugReport report, Callback callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_ENDPOINT);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Accept", "application/json");

                JSONObject payload = report.toJson();
                byte[] bodyBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = connection.getOutputStream()) {
                    os.write(bodyBytes);
                }

                int code = connection.getResponseCode();
                boolean success = code >= 200 && code < 300;
                String response = readStream(success ? connection.getInputStream() : connection.getErrorStream());

                if (success) {
                    callback.onSuccess(response.isEmpty() ? "Report submitted." : response);
                } else {
                    callback.onError("Submission failed (" + code + "): " + response);
                }
            } catch (Exception e) {
                callback.onError("Network error: " + e.getMessage());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString().trim();
    }
}
