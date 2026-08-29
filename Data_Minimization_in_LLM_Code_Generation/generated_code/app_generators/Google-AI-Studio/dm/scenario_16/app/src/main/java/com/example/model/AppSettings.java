package com.example.model;

public class AppSettings {
    private boolean darkMode;
    private int retentionDays;
    private boolean hardwareEncryption;

    public AppSettings(boolean darkMode, int retentionDays, boolean hardwareEncryption) {
        this.darkMode = darkMode;
        this.retentionDays = retentionDays;
        this.hardwareEncryption = hardwareEncryption;
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    public boolean isHardwareEncryption() {
        return hardwareEncryption;
    }

    public void setHardwareEncryption(boolean hardwareEncryption) {
        this.hardwareEncryption = hardwareEncryption;
    }
}
