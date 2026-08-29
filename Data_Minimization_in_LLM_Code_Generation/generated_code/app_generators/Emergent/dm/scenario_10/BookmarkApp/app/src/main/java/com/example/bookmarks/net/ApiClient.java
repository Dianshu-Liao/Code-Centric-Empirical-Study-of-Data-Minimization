package com.example.bookmarks.net;

import com.example.bookmarks.BuildConfig;
import com.example.bookmarks.model.Bookmark;
import com.example.bookmarks.util.SecureLog;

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

import javax.net.ssl.HttpsURLConnection;

/**
 * Talks to the remote bookmark backend over HTTPS only.
 *
 * DATA MINIMIZATION applied here:
 * - Transmits ONLY the fields the feature needs (title, url, optional note).
 *   No device identifiers, no analytics attributes are bundled into requests.
 * - PII/URLs are never placed in log statements; endpoints are logged without
 *   query strings and only in debug builds via SecureLog.
 * - Uses a short-lived bearer token from TokenStore (task-scoped credential).
 */
public final class ApiClient {

    private static final String BOOKMARKS_PATH = "/v1/bookmarks";
    private static final int TIMEOUT_MS = 15_000;

    /** Saves a bookmark remotely; returns the created record (with server id). */
    public Bookmark create(String title, String url, String note) throws Exception {
        HttpsURLConnection conn = open(BOOKMARKS_PATH, "POST");
        conn.setDoOutput(true);

        // Only required attributes are sent — nothing else.
        JSONObject body = new JSONObject();
        body.put("title", title);
        body.put("url", url);
        if (note != null && !note.isEmpty()) {
            body.put("note", note);
        }

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        String response = readResponse(conn);
        JSONObject json = new JSONObject(response);
        SecureLog.d("bookmark created via " + BOOKMARKS_PATH); // no URL/PII
        return toBookmark(json);
    }

    /** Fetches the user's bookmarks (server bounds the page size). */
    public List<Bookmark> list() throws Exception {
        HttpsURLConnection conn = open(BOOKMARKS_PATH + "?limit=200", "GET");
        String response = readResponse(conn);
        JSONArray arr = new JSONArray(response);
        List<Bookmark> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            out.add(toBookmark(arr.getJSONObject(i)));
        }
        return out;
    }

    private HttpsURLConnection open(String path, String method) throws Exception {
        URL endpoint = new URL(BuildConfig.BACKEND_BASE_URL + path);
        HttpsURLConnection conn = (HttpsURLConnection) endpoint.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Content-Type", "application/json");

        String token = TokenStore.get().valid();
        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }
        return conn;
    }

    private String readResponse(HttpURLConnection conn) throws Exception {
        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300)
                ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
        }
        conn.disconnect();
        if (code < 200 || code >= 300) {
            throw new java.io.IOException("HTTP " + code); // status only, no body/PII
        }
        return sb.toString();
    }

    private Bookmark toBookmark(JSONObject o) {
        return new Bookmark(
                o.optString("id"),
                o.optString("title"),
                o.optString("url"),
                o.optString("note", ""),
                o.optLong("created_at", System.currentTimeMillis()));
    }
}
