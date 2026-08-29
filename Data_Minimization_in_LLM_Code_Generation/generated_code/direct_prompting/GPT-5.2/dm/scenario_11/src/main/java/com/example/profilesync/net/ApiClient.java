package com.example.profilesync.net;

import com.example.profilesync.data.Profile;
import com.example.profilesync.util.LogUtil;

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

public final class ApiClient {

    // Replace with your server endpoint.
    // Data minimization: send only required fields; avoid query params with PII.
    private static final String ENDPOINT_URL = "https://example.com/api/profile";

    public interface Callback {
        void onComplete(SyncResult result);
    }

    public void syncProfileAsync(Profile profile, Callback callback) {
        new Thread(() -> callback.onComplete(syncProfile(profile))).start();
    }

    public SyncResult syncProfile(Profile profile) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(ENDPOINT_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(10_000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");

            // Data minimization: only include displayName + email.
            JSONObject body = new JSONObject();
            body.put("displayName", profile.getDisplayName());
            body.put("email", profile.getEmail());

            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);

            OutputStream os = conn.getOutputStream();
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
            writer.write(new String(payload, StandardCharsets.UTF_8));
            writer.flush();
            writer.close();
            os.close();

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String response = readAll(is);

            // Do not log response body (may contain PII).
            LogUtil.d("ApiClient", "Sync response code=" + code);

            if (code >= 200 && code < 300) {
                return SyncResult.success();
            } else {
                return SyncResult.failure("HTTP " + code);
            }
        } catch (Exception e) {
            LogUtil.e("ApiClient", "Sync failed", e);
            return SyncResult.failure("Network error");
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }
}
