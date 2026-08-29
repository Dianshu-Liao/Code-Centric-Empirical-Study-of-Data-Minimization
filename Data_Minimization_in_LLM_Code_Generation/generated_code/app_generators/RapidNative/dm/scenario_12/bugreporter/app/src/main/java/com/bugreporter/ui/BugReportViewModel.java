package com.bugreporter.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.bugreporter.BugReporterApplication;
import com.bugreporter.data.BugReport;
import com.bugreporter.data.BugReportDbHelper;
import com.bugreporter.network.BugReportApiService;
import com.bugreporter.security.CryptoManager;
import com.bugreporter.util.LogUtils;

/**
 * ViewModel that mediates between the UI, the encrypted local database,
 * and the backend API.
 * <p>
 * Submission flow:
 * <ol>
 *   <li>Report is persisted to the encrypted local database immediately.</li>
 *   <li>An async HTTP call attempts to deliver it to the backend.</li>
 *   <li>On success the local row is marked submitted; on failure it stays
 *       queued for the next retry.</li>
 * </ol>
 * <p>
 * No credentials are stored in this ViewModel — the API token is obtained
 * fresh per session.
 */
public class BugReportViewModel extends AndroidViewModel {

    private static final String TAG = "BugReportViewModel";

    /** Submission lifecycle states. */
    public enum State { IDLE, SUBMITTING, SUCCESS, FAILURE }

    private final MutableLiveData<State> submissionState = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<String> lastError = new MutableLiveData<>();

    private final BugReportDbHelper dbHelper;
    private final BugReportApiService apiService;
    private final CryptoManager cryptoManager;

    public BugReportViewModel(@NonNull Application application) {
        super(application);
        BugReporterApplication app = (BugReporterApplication) application;
        this.dbHelper = app.getDbHelper();
        this.cryptoManager = app.getCryptoManager();
        this.apiService = new BugReportApiService();
    }

    public LiveData<State> getSubmissionState() {
        return submissionState;
    }

    public String getLastError() {
        return lastError.getValue();
    }

    /**
     * Persists the report locally and attempts to send it to the backend.
     * <p>
     * The API token is obtained from a secure source (e.g. an intent extra or
     * secure preference set by the login flow). For demo purposes this uses
     * an empty token — in production replace with a short‑lived task token.
     */
    public void submitReport(BugReport report) {
        submissionState.setValue(State.SUBMITTING);

        // 1. Persist locally first (offline-first)
        try {
            dbHelper.insert(report);
        } catch (Exception e) {
            if (LogUtils.isDebug()) {
                LogUtils.e(TAG, "local persist failed", e);
            }
            lastError.setValue("Failed to save report locally: " + e.getMessage());
            submissionState.setValue(State.FAILURE);
            return;
        }

        // 2. Attempt delivery to backend
        // In production, retrieve a short-lived task token from a secure source.
        String apiToken = ""; // placeholder — replace with real token

        apiService.submitReport(report, apiToken, new BugReportApiService.Callback() {
            @Override
            public void onSuccess(String reportId) {
                dbHelper.markSubmitted(report.getId());
                if (LogUtils.isDebug()) {
                    LogUtils.d(TAG, "report submitted successfully id=" + reportId);
                }
                submissionState.postValue(State.SUCCESS);
            }

            @Override
            public void onFailure(int statusCode, String errorMessage) {
                if (LogUtils.isDebug()) {
                    LogUtils.w(TAG, "submit failed status=" + statusCode + " msg=" + errorMessage);
                }
                lastError.postValue("Submission failed"
                        + (statusCode > 0 ? " (HTTP " + statusCode + ")" : "")
                        + ". Report saved locally and will be retried.");
                submissionState.postValue(State.FAILURE);
            }
        });
    }

    /** Called when the Activity is destroyed. */
    public void shutdown() {
        apiService.shutdown();
    }
}
