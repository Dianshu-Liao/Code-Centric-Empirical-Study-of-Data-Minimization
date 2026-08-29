package com.example.bugreporter.data;

import android.content.Context;

import com.example.bugreporter.BuildConfig;
import com.example.bugreporter.model.BugReport;
import com.example.bugreporter.model.PendingReport;
import com.example.bugreporter.net.BugReportApiClient;
import com.example.bugreporter.util.Logger;

import java.util.List;

/**
 * Orchestrates submission: tries the network first, queues locally on failure,
 * and opportunistically flushes previously queued reports.
 */
public final class BugReportRepository {

    private final BugReportApiClient api;
    private final OfflineReportStore offlineStore;

    public BugReportRepository(Context context) {
        Context app = context.getApplicationContext();
        this.api = new BugReportApiClient(BuildConfig.API_ENDPOINT);
        this.offlineStore = new OfflineReportStore(app);
    }

    /**
     * @param shortLivedToken a task-specific / short-lived token, or {@code null}
     * @return {@code true} if this report reached the backend
     */
    public boolean submit(BugReport report, String shortLivedToken) {
        flushPending(shortLivedToken);

        String payload;
        try {
            payload = report.toJson().toString();
        } catch (Exception e) {
            Logger.w("Failed to serialize report");
            return false;
        }

        boolean sent = api.submit(payload, shortLivedToken);
        if (!sent) {
            offlineStore.enqueue(payload);
        }
        return sent;
    }

    private void flushPending(String shortLivedToken) {
        List<PendingReport> pending = offlineStore.peekPending();
        for (PendingReport report : pending) {
            if (api.submit(report.payload, shortLivedToken)) {
                offlineStore.delete(report.id);
            } else {
                // Stop on first failure to avoid hammering an unreachable backend.
                break;
            }
        }
    }
}
