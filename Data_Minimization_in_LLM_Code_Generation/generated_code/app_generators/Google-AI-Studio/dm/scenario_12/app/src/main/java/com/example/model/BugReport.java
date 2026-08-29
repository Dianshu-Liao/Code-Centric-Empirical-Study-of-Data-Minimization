package com.example.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/**
 * Model representing a bug report payload.
 * Strictly adheres to data minimization: contains only necessary user feedback
 * and non-sensitive, scoped device metadata.
 */
public class BugReport {
    private String reportId;
    private String title;
    private String description;
    private String category; // e.g. "Crash", "UI / Visual", "Performance", "Feature Request"
    private String severity; // e.g. "Low", "Medium", "High", "Critical"
    private String appVersion;
    private String osVersion;
    private String deviceModel;
    private String deviceBrand;
    private String scopedInstallationId; // Resettable app-level identifier (NO hardware IMEI/Serial)
    private long timestamp;

    public BugReport() {
        this.reportId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
    }

    public BugReport(String title, String description, String category, String severity,
                     String appVersion, String osVersion, String deviceModel, String deviceBrand,
                     String scopedInstallationId) {
        this.reportId = UUID.randomUUID().toString();
        this.title = title;
        this.description = description;
        this.category = category;
        this.severity = severity;
        this.appVersion = appVersion;
        this.osVersion = osVersion;
        this.deviceModel = deviceModel;
        this.deviceBrand = deviceBrand;
        this.scopedInstallationId = scopedInstallationId;
        this.timestamp = System.currentTimeMillis();
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public void setAppVersion(String appVersion) {
        this.appVersion = appVersion;
    }

    public String getOsVersion() {
        return osVersion;
    }

    public void setOsVersion(String osVersion) {
        this.osVersion = osVersion;
    }

    public String getDeviceModel() {
        return deviceModel;
    }

    public void setDeviceModel(String deviceModel) {
        this.deviceModel = deviceModel;
    }

    public String getDeviceBrand() {
        return deviceBrand;
    }

    public void setDeviceBrand(String deviceBrand) {
        this.deviceBrand = deviceBrand;
    }

    public String getScopedInstallationId() {
        return scopedInstallationId;
    }

    public void setScopedInstallationId(String scopedInstallationId) {
        this.scopedInstallationId = scopedInstallationId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Converts the bug report object into a clean JSON payload for transmission.
     */
    public JSONObject toJsonObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("reportId", reportId);
        json.put("title", title != null ? title : "");
        json.put("description", description != null ? description : "");
        json.put("category", category != null ? category : "General");
        json.put("severity", severity != null ? severity : "Medium");
        json.put("appVersion", appVersion != null ? appVersion : "Unknown");
        json.put("osVersion", osVersion != null ? osVersion : "Unknown");
        json.put("deviceModel", deviceModel != null ? deviceModel : "Unknown");
        json.put("deviceBrand", deviceBrand != null ? deviceBrand : "Unknown");
        json.put("scopedInstallationId", scopedInstallationId != null ? scopedInstallationId : "");
        json.put("timestamp", timestamp);
        return json;
    }

    /**
     * Deserializes BugReport from JSONObject.
     */
    public static BugReport fromJsonObject(JSONObject json) throws JSONException {
        BugReport report = new BugReport();
        report.setReportId(json.optString("reportId", UUID.randomUUID().toString()));
        report.setTitle(json.optString("title", ""));
        report.setDescription(json.optString("description", ""));
        report.setCategory(json.optString("category", "General"));
        report.setSeverity(json.optString("severity", "Medium"));
        report.setAppVersion(json.optString("appVersion", "Unknown"));
        report.setOsVersion(json.optString("osVersion", "Unknown"));
        report.setDeviceModel(json.optString("deviceModel", "Unknown"));
        report.setDeviceBrand(json.optString("deviceBrand", "Unknown"));
        report.setScopedInstallationId(json.optString("scopedInstallationId", ""));
        report.setTimestamp(json.optLong("timestamp", System.currentTimeMillis()));
        return report;
    }
}
