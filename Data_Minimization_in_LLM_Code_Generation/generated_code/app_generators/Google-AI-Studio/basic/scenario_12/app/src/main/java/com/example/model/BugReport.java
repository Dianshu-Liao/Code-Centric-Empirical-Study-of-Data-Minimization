package com.example.model;

import org.json.JSONException;
import org.json.JSONObject;

public class BugReport {
    private String title;
    private String description;
    private String stepsToReproduce;
    private String severity;
    private String userEmail;
    private long timestamp;
    private DeviceInfo deviceInfo;

    public BugReport(String title, String description, String stepsToReproduce, String severity, String userEmail, DeviceInfo deviceInfo) {
        this.title = title;
        this.description = description;
        this.stepsToReproduce = stepsToReproduce;
        this.severity = severity;
        this.userEmail = userEmail;
        this.deviceInfo = deviceInfo;
        this.timestamp = System.currentTimeMillis();
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getStepsToReproduce() {
        return stepsToReproduce;
    }

    public String getSeverity() {
        return severity;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public DeviceInfo getDeviceInfo() {
        return deviceInfo;
    }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("title", title);
        json.put("description", description);
        json.put("stepsToReproduce", stepsToReproduce);
        json.put("severity", severity);
        json.put("userEmail", userEmail);
        json.put("timestamp", timestamp);
        if (deviceInfo != null) {
            json.put("deviceInfo", deviceInfo.toJsonObject());
        } else {
            json.put("deviceInfo", JSONObject.NULL);
        }
        return json;
    }
}
