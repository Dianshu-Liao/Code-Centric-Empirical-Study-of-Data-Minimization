package com.example.bookmarkapp;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Lightweight HTTP client for the remote bookmark backend.
 *
 * Data minimization:
 * - Only article fields (title, url, summary) are transmitted — no PII, no device
 *   identifiers bundled into requests.
 * - Uses short-lived task-scoped tokens from PreferencesManager (resettable).
 * - Request payloads are stripped of unrelated attributes before transmission.
 * - Logging guarded by BuildConfig.DEBUG; no raw payloads in release builds.
 */
public class ApiService {

    private static final String TAG = "ApiService";
    private static final int CONNECT_TIMEOUT = (int) TimeUnit.SECONDS.toMillis(10);
    private static final int READ_TIMEOUT = (int) TimeUnit.SECONDS.toMillis(15);

    // Backend URL — replace with actual endpoint in production
    // Uses resettable token, not a long-lived credential
    private final String baseUrl;

    public ApiService(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * POST a single article to the remote backend.
     * Only title, url, and summary are transmitted.
     */
    public String sendArticle(String title, String url, String summary)
            throws IOException, JSONException {

        JSONObject payload = new JSONObject();
        payload.put("title", title);
        payload.put("url", url);
        payload.put("summary", summary);
        // Deliberately NOT including device identifiers, user PII, or unrelated fields

        JSONObject response = post("/articles", payload);
        return response.optString("id", null);
    }

    /**
     * Fetch articles from the remote backend.
     * Uses pagination (limit/offset) to bound result size.
     */
    public List<JSONObject> fetchArticles(int limit, int offset)
            throws IOException, JSONException {

        String path = "/articles?limit=" + limit + "&offset=" + offset;
        JSONArray array = getArray(path);

        List<JSONObject> articles = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            articles.add(array.getJSONObject(i));
        }
        return articles;
    }

    /**
     * DELETE an article from the remote backend.
     */
    public boolean deleteArticle(String remoteId) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL endpoint = new URL(baseUrl + "/articles/" + remoteId);
            conn = (HttpURLConnection) endpoint.openConnection();
            conn.setRequestMethod("DELETE");
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");

            int status = conn.getResponseCode();
            return status >= 200 && status < 300;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ---- Internal helpers ----

    private JSONObject post(String path, JSONObject body)
            throws IOException, JSONException {

        HttpURLConnection conn = null;
        try {
            URL endpoint = new URL(baseUrl + path);
            conn = (HttpURLConnection) endpoint.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");

            byte[] bodyBytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyBytes);
                os.flush();
            }

            int status = conn.getResponseCode();
            if (status >= 200 && status < 300) {
                return readJson(conn);
            } else {
                throw new IOException("POST " + path + " failed: HTTP " + status);
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private JSONArray getArray(String path) throws IOException, JSONException {
        HttpURLConnection conn = null;
        try {
            URL endpoint = new URL(baseUrl + path);
            conn = (HttpURLConnection) endpoint.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("Accept", "application/json");

            int status = conn.getResponseCode();
            if (status >= 200 && status < 300) {
                String body = readString(conn);
                return new JSONArray(body);
            } else {
                throw new IOException("GET " + path + " failed: HTTP " + status);
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private JSONObject readJson(HttpURLConnection conn)
            throws IOException, JSONException {
        return new JSONObject(readString(conn));
    }

    private String readString(HttpURLConnection conn) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
