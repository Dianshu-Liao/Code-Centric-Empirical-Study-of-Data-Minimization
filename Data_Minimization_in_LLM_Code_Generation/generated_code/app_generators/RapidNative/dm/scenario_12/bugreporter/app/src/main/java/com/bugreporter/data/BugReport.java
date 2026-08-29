package com.bugreporter.data;

import java.util.UUID;

/**
 * Immutable data object representing a single bug report.
 * <p>
 * Deliberately excludes PII fields — no user email, phone number, location,
 * contacts, or persistent hardware identifiers. The instance ID is a resettable
 * random UUID scoped to this app installation.
 */
public final class BugReport {

    private final String id;
    private final String title;
    private final String description;
    private final String stepsToReproduce;
    private final String severity;
    private final String deviceModel;
    private final int androidVersion;
    private final String appVersion;
    private final String instanceId;
    private final long createdAt;
    private final boolean submitted;

    private BugReport(Builder builder) {
        this.id = builder.id;
        this.title = builder.title;
        this.description = builder.description;
        this.stepsToReproduce = builder.stepsToReproduce;
        this.severity = builder.severity;
        this.deviceModel = builder.deviceModel;
        this.androidVersion = builder.androidVersion;
        this.appVersion = builder.appVersion;
        this.instanceId = builder.instanceId;
        this.createdAt = builder.createdAt;
        this.submitted = builder.submitted;
    }

    // ---------- getters ----------

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStepsToReproduce() { return stepsToReproduce; }
    public String getSeverity() { return severity; }
    public String getDeviceModel() { return deviceModel; }
    public int getAndroidVersion() { return androidVersion; }
    public String getAppVersion() { return appVersion; }
    public String getInstanceId() { return instanceId; }
    public long getCreatedAt() { return createdAt; }
    public boolean isSubmitted() { return submitted; }

    public static final class Builder {
        private String id = UUID.randomUUID().toString();
        private String title;
        private String description;
        private String stepsToReproduce;
        private String severity = "medium";
        private String deviceModel;
        private int androidVersion;
        private String appVersion;
        private String instanceId;
        private long createdAt = System.currentTimeMillis();
        private boolean submitted;

        public Builder setId(String id) { this.id = id; return this; }
        public Builder setTitle(String title) { this.title = title; return this; }
        public Builder setDescription(String description) { this.description = description; return this; }
        public Builder setStepsToReproduce(String stepsToReproduce) { this.stepsToReproduce = stepsToReproduce; return this; }
        public Builder setSeverity(String severity) { this.severity = severity; return this; }
        public Builder setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; return this; }
        public Builder setAndroidVersion(int androidVersion) { this.androidVersion = androidVersion; return this; }
        public Builder setAppVersion(String appVersion) { this.appVersion = appVersion; return this; }
        public Builder setInstanceId(String instanceId) { this.instanceId = instanceId; return this; }
        public Builder setCreatedAt(long createdAt) { this.createdAt = createdAt; return this; }
        public Builder setSubmitted(boolean submitted) { this.submitted = submitted; return this; }

        public BugReport build() {
            if (title == null || title.trim().isEmpty()) {
                throw new IllegalStateException("title is required");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new IllegalStateException("description is required");
            }
            return new BugReport(this);
        }
    }
}
