package com.example.profilesync.net;

import androidx.annotation.Nullable;

import com.example.profilesync.model.UserProfile;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CloudApiClient {

    // Replace with your real server endpoints.
    // For a quick test, you can point these to a mock server.
    private static final String BASE_URL = "https://example.com/api";
    private static final String PROFILE_URL = BASE_URL + "/profile";

    public interface ApiCallback<T> {
        void onSuccess(T result);
        void onError(String message, @Nullable Throwable t);
    }

    private final ExecutorService io = Executors.newSingleThreadExecutor();

    public void getProfile(ApiCallback<UserProfile> cb) {
        io.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(PROFILE_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());

                if (code < 200 || code >= 300) {
                    cb.onError("HTTP " + code + ": " + safe(body), null);
                    return;
                }

                UserProfile profile = parseProfile(body);
                cb.onSuccess(profile);
            } catch (Exception e) {
                cb.onError("Network error", e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public void updateProfile(UserProfile profile, ApiCallback<UserProfile> cb) {
        io.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(PROFILE_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("PUT");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conn.setRequestProperty("Accept", "application/json");

                String payload = toJson(profile).toString();
                try (OutputStream os = conn.getOutputStream();
                     BufferedWriter w = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                    w.write(payload);
                    w.flush();
                }

                int code = conn.getResponseCode();
                String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());

                if (code < 200 || code >= 300) {
                    cb.onError("HTTP " + code + ": " + safe(body), null);
                    return;
                }

                // If server returns updated profile, parse it; otherwise fall back to sent profile.
                UserProfile updated = (body == null || body.trim().isEmpty()) ? profile : parseProfile(body);
                cb.onSuccess(updated);
            } catch (Exception e) {
                cb.onError("Network error", e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static JSONObject toJson(UserProfile p) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", p.name);
        o.put("email", p.email);
        o.put("phone", p.phone);
        o.put("bio", p.bio);
        o.put("updatedAt", p.updatedAt);
        return o;
    }

    private static UserProfile parseProfile(String json) throws Exception {
        JSONObject o = new JSONObject(json);
        String name = o.optString("name", "");
        String email = o.optString("email", "");
        String phone = o.optString("phone", "");
        String bio = o.optString("bio", "");
        long updatedAt = o.optLong("updatedAt", System.currentTimeMillis());
        return new UserProfile(name, email, phone, bio, updatedAt);
    }

    @Nullable
    private static String readStream(@Nullable InputStream is) throws Exception {
        if (is == null) return null;
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }
}
