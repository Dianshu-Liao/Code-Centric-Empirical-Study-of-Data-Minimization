package com.example.bugreporter;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import org.json.JSONException;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BugReportRepository {

    public interface SubmitCallback {
        void onSuccess();

        void onFailure(@NonNull String safeMessage);
    }

    private static final long PENDING_REPORT_TTL_MS = 24L * 60L * 60L * 1000L;

    private final BugReportApiClient apiClient;
    private final DeviceInfoCollector deviceInfoCollector;
    private final TokenProvider tokenProvider;
    private final SecureLocalStore secureLocalStore;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public BugReportRepository(
            @NonNull BugReportApiClient apiClient,
            @NonNull DeviceInfoCollector deviceInfoCollector,
            @NonNull TokenProvider tokenProvider,
            @NonNull SecureLocalStore secureLocalStore
    ) {
        this.apiClient = apiClient;
        this.deviceInfoCollector = deviceInfoCollector;
        this.tokenProvider = tokenProvider;
        this.secureLocalStore = secureLocalStore;
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void submitFeedback(@NonNull String rawFeedback, @NonNull SubmitCallback callback) {
        executorService.execute(() -> {
            try {
                String sanitizedFeedback = RedactionUtil.redact(rawFeedback);
                Map<String, String> deviceInfo = deviceInfoCollector.collect();

                BugReportRequest request = new BugReportRequest(
                        System.currentTimeMillis(),
                        sanitizedFeedback,
                        deviceInfo
                );

                boolean submitted = apiClient.submit(request, tokenProvider.getShortLivedToken());
                if (submitted) {
                    secureLocalStore.clearPendingReport();
                    postSuccess(callback);
                } else {
                    cachePending(request);
                    postFailure(callback, "submission_failed");
                }
            } catch (Exception e) {
                if (BuildConfig.DEBUG) {
                    android.util.Log.d("BugReportRepository", "submit failed: " + e.getClass().getSimpleName());
                }
                postFailure(callback, "submission_error");
            }
        });
    }

    public void retryPendingIfAvailable() {
        executorService.execute(() -> {
            try {
                BugReportRequest request = secureLocalStore.loadPendingReport();
                if (request == null) {
                    return;
                }

                boolean submitted = apiClient.submit(request, tokenProvider.getShortLivedToken());
                if (submitted) {
                    secureLocalStore.clearPendingReport();
                }
            } catch (Exception e) {
                if (BuildConfig.DEBUG) {
                    android.util.Log.d("BugReportRepository", "retry skipped: " + e.getClass().getSimpleName());
                }
            }
        });
    }

    public void shutdown() {
        executorService.shutdownNow();
    }

    private void cachePending(@NonNull BugReportRequest request) throws JSONException {
        secureLocalStore.savePendingReport(request, PENDING_REPORT_TTL_MS);
    }

    private void postSuccess(@NonNull SubmitCallback callback) {
        mainHandler.post(callback::onSuccess);
    }

    private void postFailure(@NonNull SubmitCallback callback, @NonNull String safeMessage) {
        mainHandler.post(() -> callback.onFailure(safeMessage));
    }
}
