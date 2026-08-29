package com.example.scenario14.network;

import android.text.TextUtils;
import android.util.Log;

import com.example.scenario14.BuildConfig;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class NetworkLogger implements Interceptor {

    private static final String TAG = "Scenario14Network";
    private static final Set<String> SENSITIVE_KEYS = new HashSet<>(Arrays.asList(
            "token", "authorization", "password", "secret", "email", "phone", "imei", "androidid"
    ));

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        if (canLog()) {
            Log.d(TAG, "Request: " + request.method() + " " + sanitizeUrl(request.url().toString()));
        }

        long startNanos = System.nanoTime();
        try {
            Response response = chain.proceed(request);
            if (canLog()) {
                long tookMs = (System.nanoTime() - startNanos) / 1_000_000L;
                Log.d(TAG, "Response: " + response.code() + " (" + tookMs + " ms)");
            }
            return response;
        } catch (IOException exception) {
            if (canLog()) {
                Log.e(TAG, "Network failure: " + redactError(exception.getMessage()));
            }
            throw exception;
        }
    }

    private boolean canLog() {
        return BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG);
    }

    private String sanitizeUrl(String rawUrl) {
        if (TextUtils.isEmpty(rawUrl) || !rawUrl.contains("?")) {
            return rawUrl;
        }
        String[] parts = rawUrl.split("\\?", 2);
        String base = parts[0];
        String query = parts[1];
        StringBuilder sanitizedQuery = new StringBuilder();
        String[] pairs = query.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String pair = pairs[i];
            String[] kv = pair.split("=", 2);
            String key = kv[0];
            String value = kv.length > 1 ? kv[1] : "";
            if (SENSITIVE_KEYS.contains(key.toLowerCase())) {
                value = "***";
            }
            sanitizedQuery.append(key).append("=").append(value);
            if (i < pairs.length - 1) {
                sanitizedQuery.append("&");
            }
        }
        return base + "?" + sanitizedQuery;
    }

    private String redactError(String message) {
        if (message == null) {
            return "unknown";
        }
        String redacted = message;
        for (String sensitive : SENSITIVE_KEYS) {
            redacted = redacted.replaceAll("(?i)" + sensitive + "=[^\\s&]+", sensitive + "=***");
        }
        return redacted;
    }
}
