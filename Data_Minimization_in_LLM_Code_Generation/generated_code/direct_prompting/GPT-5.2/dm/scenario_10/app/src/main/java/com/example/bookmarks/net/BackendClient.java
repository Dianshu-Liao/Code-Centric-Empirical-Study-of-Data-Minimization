package com.example.bookmarks.net;

import androidx.annotation.NonNull;

import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.data.TokenStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight HTTP client using HttpURLConnection (no extra permissions beyond INTERNET).
 * Data minimization:
 * - Sends only title + url for bookmark creation.
 * - Uses short-lived bearer token stored encrypted (TokenStore).
 * - Avoids logging request/response bodies.
 */
public final class BackendClient {

    // Replace with your backend base URL.
    // For Android emulator to host machine: http://10.0.2.2:8080
    private static final String BASE_URL = "https://example.com";
    private static final String PATH_BOOKMARKS = "/api/bookmarks";
    private static final String PATH_TOKEN = "/api/token";

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    private final boolean debug;
    private final TokenStore tokenStore;

    public BackendClient(boolean debug, @NonNull TokenStore tokenStore) {
        this.debug = debug;
        this.tokenStore = tokenStore;
    }

    public void saveBookmark(@NonNull Bookmark bookmark, @NonNull BookmarkRepository.Callback<Void> cb) {
        new Thread(() -> {
            try {
                ensureToken();
                String token = tokenStore.getValidTokenOrNull();
                if (token == null) {
                    cb.onError("Authentication unavailable");
                    return;
                }

                JSONObject body = new JSONObject();
                body.put("title", bookmark.title);
                body.put("url", bookmark.url);

                HttpURLConnection conn = openConnection(new URL(BASE_URL + PATH_BOOKMARKS), "POST", token);
                writeJson(conn, body);

                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    cb.onSuccess(null);
                } else {
                    cb.onError("Server error (" + code + ")");
                }
                conn.disconnect();
            } catch (Exception e) {
                cb.onError("Network error");
                if (debug) {
                    android.util.Log.w("BackendClient", "saveBookmark failed", e);
                }
            }
        }).start();
    }

    public void fetchBookmarks(@NonNull BookmarkRepository.Callback<List<Bookmark>> cb) {
        new Thread(() -> {
            try {
                ensureToken();
                String token = tokenStore.getValidTokenOrNull();
                if (token == null) {
                    cb.onError("Authentication unavailable");
                    return;
                }

                HttpURLConnection conn = openConnection(new URL(BASE_URL + PATH_BOOKMARKS), "GET", token);
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    String json = readAll(conn.getInputStream());
                    JSONArray arr = new JSONArray(json);

                    List<Bookmark> out = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        // Only read required fields; ignore extras to minimize processing.
                        String title = o.optString("title", "");
                        String url = o.optString("url", "");
                        if (!title.isEmpty() && !url.isEmpty()) {
                            out.add(new Bookmark(title, url));
                        }
                    }
                    cb.onSuccess(out);
                } else {
                    cb.onError("Server error (" + code + ")");
                }
                conn.disconnect();
            } catch (Exception e) {
                cb.onError("Network error");
                if (debug) {
                    android.util.Log.w("BackendClient", "fetchBookmarks failed", e);
                }
            }
        }).start();
    }

    private void ensureToken() {
        // If token exists and is valid, do nothing.
        if (tokenStore.getValidTokenOrNull() != null) return;

        // Otherwise, fetch a short-lived token from backend.
        // This is a placeholder flow; backend should return { "token": "...", "expiresAtEpochMs": 123 }.
        try {
            HttpURLConnection conn = openConnection(new URL(BASE_URL + PATH_TOKEN), "POST", null);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

            // Data minimization: do not send device identifiers or PII.
            JSONObject body = new JSONObject();
            body.put("grantType", "anonymous");
            writeJson(conn, body);

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String json = readAll(conn.getInputStream());
                JSONObject o = new JSONObject(json);
                String token = o.optString("token", null);
                long expiresAt = o.optLong("expiresAtEpochMs", 0L);

                // If backend doesn't provide expiry, default to 15 minutes.
                if (expiresAt <= 0L) {
                    expiresAt = System.currentTimeMillis() + 15L * 60L * 1000L;
                }

                if (token != null && !token.isEmpty()) {
                    tokenStore.saveToken(token, expiresAt);
                }
            }
            conn.disconnect();
        } catch (Exception e) {
            if (debug) {
                android.util.Log.w("BackendClient", "ensureToken failed", e);
            }
            // Leave token absent; caller will surface auth unavailable.
        }
    }

    private static HttpURLConnection openConnection(URL url, String method, String bearerTokenOrNull) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        conn.setUseCaches(false);
        conn.setRequestProperty("Accept", "application/json");
        if (bearerTokenOrNull != null) {
            conn.setRequestProperty("Authorization", "Bearer " + bearerTokenOrNull);
        }
        if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        }
        return conn;
    }

    private static void writeJson(HttpURLConnection conn, JSONObject body) throws Exception {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
    }

    private static String readAll(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }
}
