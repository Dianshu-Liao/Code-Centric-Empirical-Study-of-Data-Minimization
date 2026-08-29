package com.example.bugreporter.model;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A single bug report: the user-provided feedback plus a device information snapshot.
 */
public class BugReport {

    public final String title;
    public final String description;
    public final String severity;
    public final String contactEmail;
    public final long createdAtEpochMillis;
    public final DeviceInfo deviceInfo;

    public BugReport(String title,
                     String description,
                     String severity,
                     String contactEmail,
                     long createdAtEpochMillis,
                     DeviceInfo deviceInfo) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.contactEmail = contactEmail;
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.deviceInfo = deviceInfo;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("title", title);
        json.put("description", description);
        json.put("severity", severity);
        json.put("contactEmail", contactEmail == null ? "" : contactEmail);
        json.put("createdAt", createdAtEpochMillis);
        json.put("device", deviceInfo != null ? deviceInfo.toJson() : JSONObject.NULL);
        return json;
    }
}
