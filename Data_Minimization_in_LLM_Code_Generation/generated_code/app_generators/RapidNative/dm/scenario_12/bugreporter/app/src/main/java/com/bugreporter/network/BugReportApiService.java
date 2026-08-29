package com.bugreporter.network;

import android.os.Handler;
import android.os.Looper;

import com.bugreporter.BuildConfig;
import com.bugreporter.data.BugReport;
import com.bugreporter.util.LogUtils;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight HTTP client that submits bug reports to the backend API.
 * <p>
 * <b>Design decisions for data minimization:</b>
 * <ul>
 *   <li>POST body contains only the fields needed for triage — no PII in URL
 *       query parameters.</li>
 *   <li>Authentication uses a short‑lived task token obtained per‑session,
 *       not a long‑lived credential baked into the app.</li>
 *   <li>Connection and read timeouts are capped at 15 seconds to avoid
 *       resource leaks.</li>
 * </ul>
 */
public final class BugReportApiService {

    private static final String TAG = "BugReportApiService";
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Callback invoked on the main thread. */
    public interface Callback {
        void onSuccess(String reportId);
        void onFailure(int statusCode, String errorMessage);
    }

    /**
     * Submits a bug report asynchronously. The callback is delivered on the
     * main thread.
     *
     * @param report   the report to submit
     * @param apiToken a short‑lived task token (NOT a long‑lived credential)
     * @param callback result callback
     */
    public void submitReport(BugReport report, String apiToken, Callback callback) {
        executor.execute(() -> {
            try {
                JSONObject payload = buildPayload(report);
                String result = postJson("reports", payload, apiToken);
                JSONObject response = new JSONObject(result);
                String reportId = response.optString("id", report.getId());
                mainHandler.post(() -> callback.onSuccess(reportId));
            } catch (Exception e) {
                if (LogUtils.isDebug()) {
                    LogUtils.e(TAG, "submitReport failed", e);
                }
                mainHandler.post(() -> callback.onFailure(-1, e.getMessage()));
            }
        });
    }

    // ---------- private ----------

    private String postJson(String path, JSONObject payload, String apiToken) throws Exception {
        String url = BuildConfig.API_BASE_URL + path;
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiToken);

            byte[] body = payload.toString().getBytes("UTF-8");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
                os.flush();
            }

            int status = conn.getResponseCode();
            if (status >= 200 && status < 300) {
                return readStream(conn);
            } else {
                String errorBody = readErrorStream(conn);
                throw new ApiException(status, errorBody);
            }
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Builds the JSON payload. Only includes fields the backend actually needs.
     * No PII — no email, phone, contacts, location, or hardware IDs.
     */
    private JSONObject buildPayload(BugReport report) throws Exception {
        JSONObject json = new JSONObject();
        json.put("id", report.getId());
        json.put("title", report.getTitle());
        json.put("description", report.getDescription());
        json.put("steps_to_reproduce",
                report.getStepsToReproduce() != null ? report.getStepsToReproduce() : "");
        json.put("severity", report.getSeverity());
        json.put("device_model", report.getDeviceModel());
        json.put("android_version", report.getAndroidVersion());
        json.put("app_version", report.getAppVersion());
        json.put("instance_id", report.getInstanceId());
        json.put("created_at", report.getCreatedAt());
        json.put("client_timestamp", System.currentTimeMillis());
        return json;
    }

    private String readStream(HttpURLConnection conn) throws Exception {
        java.io.InputStream is = conn.getInputStream();
        java.util.Scanner s = new java.util.Scanner(is, "UTF-8").useDelimiter("\\A");
        return s.hasNext() ? s.next() : "";
    }

    private String readErrorStream(HttpURLConnection conn) throws Exception {
        java.io.InputStream es = conn.getErrorStream();
        if (es == null) return "";
        java.util.Scanner s = new java.util.Scanner(es, "UTF-8").useDelimiter("\\A");
        return s.hasNext() ? s.next() : "";
    }

    /** Shuts down the background executor. */
    public void shutdown() {
        executor.shutdown();
    }

    /** Internal exception carrying the HTTP status code. */
    public static final class ApiException extends Exception {
        private final int statusCode;

        ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
