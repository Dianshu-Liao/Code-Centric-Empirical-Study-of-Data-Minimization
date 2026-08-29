package com.example.bugreporter.model;

public class BugReport {
    private final String feedback;
    private final String deviceModel;
    private final String deviceManufacturer;
    private final String androidVersion;

    public BugReport(String feedback, String deviceModel, String deviceManufacturer, String androidVersion) {
        this.feedback = feedback;
        this.deviceModel = deviceModel;
        this.deviceManufacturer = deviceManufacturer;
        this.androidVersion = androidVersion;
    }

    public String getFeedback() {
        return feedback;
    }

    public String getDeviceModel() {
        return deviceModel;
    }

    public String getDeviceManufacturer() {
        return deviceManufacturer;
    }

    public String getAndroidVersion() {
        return androidVersion;
    }
}
