package com.example.apilogger.network;

import android.os.Handler;
import android.os.Looper;

import com.example.apilogger.model.Post;
import com.example.apilogger.util.AppLogger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight network client built on top of {@link HttpURLConnection}.
 *
 * <p>It performs the request on a background thread, logs every request and
 * response for troubleshooting via {@link AppLogger}, parses the JSON payload
 * and delivers the result on the main thread.</p>
 */
public class ApiClient {

    private static final String BASE_URL = "https://jsonplaceholder.typicode.com/posts";
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * Fetches the list of posts from the remote API.
     *
     * @param callback delivered on the UI thread.
     */
    public void fetchPosts(final ApiCallback callback) {
        executor.execute(() -> {
            final String method = "GET";
            final String url = BASE_URL;
            HttpURLConnection connection = null;
            final long startTime = System.currentTimeMillis();

            AppLogger.logRequest(method, url, startTime);

            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "ApiLogger-Android/1.0");

                final int statusCode = connection.getResponseCode();
                final String body = readBody(connection, statusCode);
                final long duration = System.currentTimeMillis() - startTime;

                AppLogger.logResponse(url, statusCode, duration, body);

                if (statusCode >= 200 && statusCode < 300) {
                    final List<Post> posts = parsePosts(body);
                    AppLogger.info("Parsed " + posts.size() + " posts successfully.");
                    deliverSuccess(callback, posts);
                } else {
                    final String error = "HTTP error " + statusCode;
                    AppLogger.error(error, null);
                    deliverError(callback, error);
                }
            } catch (Exception e) {
                AppLogger.error("Network request failed for " + url, e);
                deliverError(callback, "Request failed: " + e.getMessage());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private String readBody(HttpURLConnection connection, int statusCode) throws IOException {
        InputStream stream = (statusCode >= 200 && statusCode < 400)
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (stream == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private List<Post> parsePosts(String json) throws Exception {
        List<Post> posts = new ArrayList<>();
        JSONArray array = new JSONArray(json);
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            posts.add(new Post(
                    obj.optInt("id"),
                    obj.optInt("userId"),
                    obj.optString("title"),
                    obj.optString("body")
            ));
        }
        return posts;
    }

    private void deliverSuccess(final ApiCallback callback, final List<Post> posts) {
        mainHandler.post(() -> callback.onSuccess(posts));
    }

    private void deliverError(final ApiCallback callback, final String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    /** Releases the background executor. Call when no longer needed. */
    public void shutdown() {
        executor.shutdown();
    }
}
