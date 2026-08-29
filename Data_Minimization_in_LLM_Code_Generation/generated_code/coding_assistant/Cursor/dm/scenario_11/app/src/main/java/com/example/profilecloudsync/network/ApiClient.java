package com.example.profilecloudsync.network;

import android.util.Log;

import com.example.profilecloudsync.BuildConfig;
import com.example.profilecloudsync.model.UserProfile;

import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ApiClient {
    private static final String TAG = "ApiClient";
    private static final String ENDPOINT = "https://example.com/api/profile/sync";

    public SyncResult syncProfile(UserProfile profile, String shortLivedToken) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(ENDPOINT);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Authorization", "Bearer " + shortLivedToken);

            JSONObject requestBody = profile.toSyncJson();
            byte[] body = requestBody.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream os = connection.getOutputStream()) {
                os.write(body);
            }

            int statusCode = connection.getResponseCode();
            boolean ok = statusCode >= 200 && statusCode < 300;
            return new SyncResult(ok, statusCode, ok ? "ok" : "server_error");
        } catch (Exception e) {
            if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Sync failed: " + e.getClass().getSimpleName());
            }
            return new SyncResult(false, 0, "network_error");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
