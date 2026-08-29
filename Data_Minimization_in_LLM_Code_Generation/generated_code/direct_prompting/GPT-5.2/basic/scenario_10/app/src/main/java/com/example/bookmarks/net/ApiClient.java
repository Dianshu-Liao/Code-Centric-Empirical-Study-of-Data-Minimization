package com.example.bookmarks.net;

import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.data.BookmarkRepository;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ApiClient {

    // Replace with your backend base URL.
    // Expected endpoints:
    // GET    {BASE_URL}/bookmarks
    // POST   {BASE_URL}/bookmarks   body: {"title":"...","url":"..."}
    // DELETE {BASE_URL}/bookmarks/{id}
    //
    // Response examples:
    // GET:  [{"id":"1","title":"T","url":"https://...","createdAt":1710000000}, ...]
    // POST: {"id":"1","title":"T","url":"https://...","createdAt":1710000000}
    public static final String BASE_URL = "https://example.com/api";

    private static final int TIMEOUT_MS = 15000;

    public void listBookmarks(BookmarkRepository.Callback<List<Bookmark>> cb) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = open("GET", "/bookmarks");
                int code = conn.getResponseCode();
                String body = readBody(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                if (code >= 200 && code < 300) {
                    JSONArray arr = new JSONArray(body);
                    List<Bookmark> out = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        out.add(parseBookmark(arr.getJSONObject(i)));
                    }
                    cb.onSuccess(out);
                } else {
                    cb.onError("Load failed (" + code + "): " + safeMessage(body));
                }
            } catch (Exception e) {
                cb.onError("Load failed: " + e.getMessage());
            }
        }).start();
    }

    public void createBookmark(String title, String url, BookmarkRepository.Callback<Bookmark> cb) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = open("POST", "/bookmarks");
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setDoOutput(true);

                JSONObject payload = new JSONObject();
                payload.put("title", title);
                payload.put("url", url);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes("UTF-8"));
                }

                int code = conn.getResponseCode();
                String body = readBody(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                if (code >= 200 && code < 300) {
                    JSONObject obj = new JSONObject(body);
                    cb.onSuccess(parseBookmark(obj));
                } else {
                    cb.onError("Save failed (" + code + "): " + safeMessage(body));
                }
            } catch (Exception e) {
                cb.onError("Save failed: " + e.getMessage());
            }
        }).start();
    }

    public void deleteBookmark(String id, BookmarkRepository.Callback<Void> cb) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = open("DELETE", "/bookmarks/" + encodePath(id));
                int code = conn.getResponseCode();
                String body = readBody(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                if (code >= 200 && code < 300) {
                    cb.onSuccess(null);
                } else {
                    cb.onError("Delete failed (" + code + "): " + safeMessage(body));
                }
            } catch (Exception e) {
                cb.onError("Delete failed: " + e.getMessage());
            }
        }).start();
    }

    private HttpURLConnection open(String method, String path) throws Exception {
        URL url = new URL(BASE_URL + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("Accept", "application/json");
        return conn;
    }

    private static String readBody(InputStream is) throws Exception {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return sb.toString();
    }

    private static Bookmark parseBookmark(JSONObject obj) {
        String id = obj.optString("id", UUID.randomUUID().toString());
        String title = obj.optString("title", "");
        String url = obj.optString("url", "");
        long createdAt = obj.optLong("createdAt", System.currentTimeMillis());
        return new Bookmark(id, title, url, createdAt);
    }

    private static String safeMessage(String body) {
        if (body == null) return "";
        body = body.trim();
        if (body.length() > 200) body = body.substring(0, 200) + "...";
        return body;
    }

    private static String encodePath(String s) {
        // Minimal path encoding for IDs; backend should accept UUIDs etc.
        if (s == null) return "";
        return s.replace(" ", "%20");
    }
}
