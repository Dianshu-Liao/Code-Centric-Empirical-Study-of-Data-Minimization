package com.example.bugreporter;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.Map;

public class BugReportRequest {

    private final long submittedAtEpochMs;
    private final String userFeedback;
    private final Map<String, String> deviceInfo;

    public BugReportRequest(long submittedAtEpochMs, @NonNull String userFeedback, @NonNull Map<String, String> deviceInfo) {
        this.submittedAtEpochMs = submittedAtEpochMs;
        this.userFeedback = userFeedback;
        this.deviceInfo = deviceInfo;
    }

    @NonNull
    public JSONObject toJson() {
        JSONObject root = new JSONObject();
        JSONObject device = new JSONObject();
        try {
            root.put("submittedAtEpochMs", submittedAtEpochMs);
            root.put("userFeedback", userFeedback);
            for (Map.Entry<String, String> entry : deviceInfo.entrySet()) {
                device.put(entry.getKey(), entry.getValue());
            }
            root.put("deviceInfo", device);
        } catch (JSONException ignored) {
            // Safe no-op for lightweight sample.
        }
        return root;
    }

    @NonNull
    public String toJsonString() {
        return toJson().toString();
    }

    @NonNull
    public static BugReportRequest fromJsonString(@NonNull String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONObject deviceObj = root.optJSONObject("deviceInfo");
        java.util.HashMap<String, String> deviceMap = new java.util.HashMap<>();

        if (deviceObj != null) {
            Iterator<String> keys = deviceObj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                deviceMap.put(key, deviceObj.optString(key, ""));
            }
        }

        return new BugReportRequest(
                root.optLong("submittedAtEpochMs", System.currentTimeMillis()),
                root.optString("userFeedback", ""),
                deviceMap
        );
    }
}
