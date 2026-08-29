package com.example.articlebookmarks;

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

public class BookmarkRepository {

    private static final String BACKEND_URL = "https://example.com/api/bookmarks";
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public void saveBookmark(Article article, BookmarkCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(BACKEND_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                JSONObject body = new JSONObject();
                body.put("title", article.getTitle());
                body.put("url", article.getUrl());

                try (OutputStream os = connection.getOutputStream()) {
                    byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(bytes);
                    os.flush();
                }

                int responseCode = connection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    callback.onSuccess(article);
                } else {
                    String errorBody = readStream(connection.getErrorStream());
                    if (errorBody == null || errorBody.trim().isEmpty()) {
                        errorBody = "Failed with HTTP " + responseCode;
                    }
                    callback.onError(errorBody);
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

    public void shutdown() {
        executorService.shutdownNow();
    }

    private String readStream(InputStream stream) {
        if (stream == null) {
            return null;
        }

        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        } catch (Exception ignored) {
            return null;
        }
        return builder.toString();
    }
}
