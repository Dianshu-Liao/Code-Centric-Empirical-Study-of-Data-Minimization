package com.example.net;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.BuildConfig;
import com.example.model.BugReport;
import com.example.util.DataMinimizer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository for submitting bug reports to the backend API and managing local cached reports.
 * Implements strict logging guards, HTTPS transmission, and automated retention cleanup.
 */
public class BugReportRepository {

    private static final String TAG = "BugReportRepo";
    private static final String DEFAULT_API_ENDPOINT = "https://httpbin.org/post"; // Secure mock HTTPS backend
    private static final String CACHE_PREF_NAME = "bug_reports_cache";
    private static final String KEY_REPORTS_JSON = "cached_reports_list";
    private static final long RETENTION_PERIOD_MS = 7L * 24 * 60 * 60 * 1000; // 7 days retention limit

    private final Context context;
    private final ExecutorService executor;

    public interface SubmissionCallback {
        void onSuccess(String responseMessage);
        void onError(String errorMessage);
    }

    public BugReportRepository(Context context) {
        this.context = context.getApplicationContext();
        this.executor = Executors.newSingleThreadExecutor();
        // Trigger automatic expired cache cleanup upon repository initialization
        cleanupExpiredReports();
    }

    /**
     * Asynchronously submits a bug report to the backend API over HTTPS.
     */
    public void submitReport(final BugReport rawReport, final SubmissionCallback callback) {
        executor.execute(() -> {
            // Step 1: Enforce Data Minimization & PII redaction on report data
            BugReport sanitizedReport = DataMinimizer.sanitizeReport(rawReport);

            try {
                JSONObject payload = sanitizedReport.toJsonObject();

                // Safe debug-only log guard (BuildConfig.DEBUG check)
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Submitting sanitized bug report ID: " + sanitizedReport.getReportId());
                }

                URL url = new URL(DEFAULT_API_ENDPOINT);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setConnectTimeout(10000); // 10s timeout
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);

                // Write payload
                byte[] input = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    StringBuilder response = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            response.append(line.trim());
                        }
                    }

                    // Save locally in cached history with retention timestamp
                    cacheReportLocally(sanitizedReport);

                    if (callback != null) {
                        callback.onSuccess("Bug report submitted successfully! Server response code: " + code);
                    }
                } else {
                    if (callback != null) {
                        callback.onError("Server returned status code " + code);
                    }
                }

                conn.disconnect();

            } catch (Exception e) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Error submitting bug report", e);
                }
                // Save report locally so user doesn't lose work
                cacheReportLocally(sanitizedReport);

                if (callback != null) {
                    callback.onError("Connection error: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Caches a bug report locally using SharedPreferences with timestamp for retention audit.
     */
    private synchronized void cacheReportLocally(BugReport report) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(CACHE_PREF_NAME, Context.MODE_PRIVATE);
            String rawJson = prefs.getString(KEY_REPORTS_JSON, "[]");
            JSONArray array = new JSONArray(rawJson);

            array.put(report.toJsonObject());

            prefs.edit().putString(KEY_REPORTS_JSON, array.toString()).apply();
        } catch (JSONException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to cache bug report locally", e);
            }
        }
    }

    /**
     * Retrieves stored bug reports, removing any expired records (Data Minimization retention compliance).
     */
    public synchronized List<BugReport> getCachedReports() {
        List<BugReport> reports = new ArrayList<>();
        long now = System.currentTimeMillis();

        try {
            SharedPreferences prefs = context.getSharedPreferences(CACHE_PREF_NAME, Context.MODE_PRIVATE);
            String rawJson = prefs.getString(KEY_REPORTS_JSON, "[]");
            JSONArray array = new JSONArray(rawJson);
            JSONArray validArray = new JSONArray();

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                BugReport report = BugReport.fromJsonObject(obj);

                // Check time-based retention expiry (7-day rule)
                if ((now - report.getTimestamp()) < RETENTION_PERIOD_MS) {
                    reports.add(report);
                    validArray.put(obj);
                }
            }

            // Update storage with non-expired entries
            if (validArray.length() != array.length()) {
                prefs.edit().putString(KEY_REPORTS_JSON, validArray.toString()).apply();
            }

        } catch (JSONException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error reading cached bug reports", e);
            }
        }

        return reports;
    }

    /**
     * Audits and purges all locally cached reports that have exceeded the retention limit.
     */
    public synchronized void cleanupExpiredReports() {
        getCachedReports(); // Triggers time-based expiry purge internally
    }

    /**
     * Explicitly clears all cached bug reports upon user request or session reset.
     */
    public synchronized void clearAllReports() {
        SharedPreferences prefs = context.getSharedPreferences(CACHE_PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }
}
