package com.example.profilesync;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ProfileSyncApi {
    // Public test endpoint for a lightweight demo.
    private static final String SYNC_ENDPOINT = "https://httpbin.org/post";

    public SyncResult syncProfile(UserProfile profile) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(SYNC_ENDPOINT);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setDoOutput(true);

            byte[] payload = profile.toJson().toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload);
                os.flush();
            }

            int code = connection.getResponseCode();
            String responseBody = readStream(code >= 200 && code < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream());

            boolean success = code >= 200 && code < 300;
            String msg = success ? "Sync completed" : "Server error";
            if (responseBody != null && !responseBody.trim().isEmpty()) {
                msg = msg + ": " + responseBody;
            }
            return new SyncResult(success, msg, code);
        } catch (IOException | JSONException e) {
            return new SyncResult(false, "Sync failed: " + e.getMessage(), -1);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }
}
