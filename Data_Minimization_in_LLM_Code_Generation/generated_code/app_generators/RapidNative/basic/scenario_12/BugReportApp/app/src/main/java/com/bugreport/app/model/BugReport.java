package com.bugreport.app.model;

import com.google.gson.annotations.SerializedName;

/**
 * Represents a bug report containing device information and user feedback.
 */
public class BugReport {

    @SerializedName("report_id")
    private String reportId;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("severity")
    private String severity;

    @SerializedName("steps_to_reproduce")
    private String stepsToReproduce;

    @SerializedName("expected_behavior")
    private String expectedBehavior;

    @SerializedName("actual_behavior")
    private String actualBehavior;

    @SerializedName("device_manufacturer")
    private String deviceManufacturer;

    @SerializedName("device_model")
    private String deviceModel;

    @SerializedName("device_codename")
    private String deviceCodename;

    @SerializedName("android_version")
    private String androidVersion;

    @SerializedName("android_sdk")
    private int androidSdk;

    @SerializedName("app_version_name")
    private String appVersionName;

    @SerializedName("app_version_code")
    private int appVersionCode;

    @SerializedName("screen_resolution")
    private String screenResolution;

    @SerializedName("screen_density")
    private String screenDensity;

    @SerializedName("available_memory_mb")
    private long availableMemoryMb;

    @SerializedName("total_memory_mb")
    private long totalMemoryMb;

    @SerializedName("available_storage_mb")
    private long availableStorageMb;

    @SerializedName("is_connected_to_wifi")
    private boolean isConnectedToWifi;

    @SerializedName("network_type")
    private String networkType;

    @SerializedName("battery_level")
    private int batteryLevel;

    @SerializedName("is_charging")
    private boolean isCharging;

    @SerializedName("locale")
    private String locale;

    @SerializedName("timestamp")
    private long timestamp;

    @SerializedName("logcat_snippet")
    private String logcatSnippet;

    // ── Constructors ────────────────────────────────────────────

    public BugReport() {
        this.timestamp = System.currentTimeMillis();
    }

    // ── Getters & Setters ───────────────────────────────────────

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

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getStepsToReproduce() {
        return stepsToReproduce;
    }

    public void setStepsToReproduce(String stepsToReproduce) {
        this.stepsToReproduce = stepsToReproduce;
    }

    public String getExpectedBehavior() {
        return expectedBehavior;
    }

    public void setExpectedBehavior(String expectedBehavior) {
        this.expectedBehavior = expectedBehavior;
    }

    public String getActualBehavior() {
        return actualBehavior;
    }

    public void setActualBehavior(String actualBehavior) {
        this.actualBehavior = actualBehavior;
    }

    public String getDeviceManufacturer() {
        return deviceManufacturer;
    }

    public void setDeviceManufacturer(String deviceManufacturer) {
        this.deviceManufacturer = deviceManufacturer;
    }

    public String getDeviceModel() {
        return deviceModel;
    }

    public void setDeviceModel(String deviceModel) {
        this.deviceModel = deviceModel;
    }

    public String getDeviceCodename() {
        return deviceCodename;
    }

    public void setDeviceCodename(String deviceCodename) {
        this.deviceCodename = deviceCodename;
    }

    public String getAndroidVersion() {
        return androidVersion;
    }

    public void setAndroidVersion(String androidVersion) {
        this.androidVersion = androidVersion;
    }

    public int getAndroidSdk() {
        return androidSdk;
    }

    public void setAndroidSdk(int androidSdk) {
        this.androidSdk = androidSdk;
    }

    public String getAppVersionName() {
        return appVersionName;
    }

    public void setAppVersionName(String appVersionName) {
        this.appVersionName = appVersionName;
    }

    public int getAppVersionCode() {
        return appVersionCode;
    }

    public void setAppVersionCode(int appVersionCode) {
        this.appVersionCode = appVersionCode;
    }

    public String getScreenResolution() {
        return screenResolution;
    }

    public void setScreenResolution(String screenResolution) {
        this.screenResolution = screenResolution;
    }

    public String getScreenDensity() {
        return screenDensity;
    }

    public void setScreenDensity(String screenDensity) {
        this.screenDensity = screenDensity;
    }

    public long getAvailableMemoryMb() {
        return availableMemoryMb;
    }

    public void setAvailableMemoryMb(long availableMemoryMb) {
        this.availableMemoryMb = availableMemoryMb;
    }

    public long getTotalMemoryMb() {
        return totalMemoryMb;
    }

    public void setTotalMemoryMb(long totalMemoryMb) {
        this.totalMemoryMb = totalMemoryMb;
    }

    public long getAvailableStorageMb() {
        return availableStorageMb;
    }

    public void setAvailableStorageMb(long availableStorageMb) {
        this.availableStorageMb = availableStorageMb;
    }

    public boolean isConnectedToWifi() {
        return isConnectedToWifi;
    }

    public void setConnectedToWifi(boolean connectedToWifi) {
        isConnectedToWifi = connectedToWifi;
    }

    public String getNetworkType() {
        return networkType;
    }

    public void setNetworkType(String networkType) {
        this.networkType = networkType;
    }

    public int getBatteryLevel() {
        return batteryLevel;
    }

    public void setBatteryLevel(int batteryLevel) {
        this.batteryLevel = batteryLevel;
    }

    public boolean isCharging() {
        return isCharging;
    }

    public void setCharging(boolean charging) {
        isCharging = charging;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getLogcatSnippet() {
        return logcatSnippet;
    }

    public void setLogcatSnippet(String logcatSnippet) {
        this.logcatSnippet = logcatSnippet;
    }
}
