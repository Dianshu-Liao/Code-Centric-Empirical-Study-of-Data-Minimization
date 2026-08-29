package com.example.bookmarks.network;

import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import com.example.bookmarks.BuildConfig;
import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.util.RedactionUtils;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class BackendApiClient {
    private static final String TAG = "BackendApiClient";

    public void saveBookmark(String backendUrl, Bookmark bookmark, String token) throws Exception {
        if (TextUtils.isEmpty(backendUrl)) {
            throw new IllegalArgumentException("Backend URL is required");
        }
        String cleanBackendUrl = RedactionUtils.normalizeBackendUrl(backendUrl);
        URL url = new URL(cleanBackendUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (!TextUtils.isEmpty(token)) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }

        JSONObject payload = new JSONObject();
        payload.put("title", bookmark.getTitle());
        payload.put("url", RedactionUtils.sanitizeArticleUrl(bookmark.getUrl()));
        payload.put("savedAt", bookmark.getCreatedAtEpochMs());
        payload.put("clientSdkInt", Build.VERSION.SDK_INT);

        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = connection.getOutputStream()) {
            os.write(body);
        }

        int code = connection.getResponseCode();
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Bookmark upload response: " + code);
        }
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("Upload failed with HTTP " + code);
        }
        connection.disconnect();
    }
}
