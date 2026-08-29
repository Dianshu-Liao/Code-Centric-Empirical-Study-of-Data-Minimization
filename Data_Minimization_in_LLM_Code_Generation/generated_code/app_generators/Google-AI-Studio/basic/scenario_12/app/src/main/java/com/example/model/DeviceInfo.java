package com.example.model;

import org.json.JSONException;
import org.json.JSONObject;

public class DeviceInfo {
    private String manufacturer;
    private String model;
    private String brand;
    private String device;
    private String androidVersion;
    private int sdkVersion;
    private String displayResolution;
    private String appVersion;
    private long totalMemoryBytes;
    private long freeMemoryBytes;

    public DeviceInfo() {}

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getDevice() {
        return device;
    }

    public void setDevice(String device) {
        this.device = device;
    }

    public String getAndroidVersion() {
        return androidVersion;
    }

    public void setAndroidVersion(String androidVersion) {
        this.androidVersion = androidVersion;
    }

    public int getSdkVersion() {
        return sdkVersion;
    }

    public void setSdkVersion(int sdkVersion) {
        this.sdkVersion = sdkVersion;
    }

    public String getDisplayResolution() {
        return displayResolution;
    }

    public void setDisplayResolution(String displayResolution) {
        this.displayResolution = displayResolution;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public void setAppVersion(String appVersion) {
        this.appVersion = appVersion;
    }

    public long getTotalMemoryBytes() {
        return totalMemoryBytes;
    }

    public void setTotalMemoryBytes(long totalMemoryBytes) {
        this.totalMemoryBytes = totalMemoryBytes;
    }

    public long getFreeMemoryBytes() {
        return freeMemoryBytes;
    }

    public void setFreeMemoryBytes(long freeMemoryBytes) {
        this.freeMemoryBytes = freeMemoryBytes;
    }

    public JSONObject toJsonObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("manufacturer", manufacturer);
        json.put("model", model);
        json.put("brand", brand);
        json.put("device", device);
        json.put("androidVersion", androidVersion);
        json.put("sdkVersion", sdkVersion);
        json.put("displayResolution", displayResolution);
        json.put("appVersion", appVersion);
        json.put("totalMemoryBytes", totalMemoryBytes);
        json.put("freeMemoryBytes", freeMemoryBytes);
        return json;
    }

    public String toFormattedString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Device: ").append(manufacturer).append(" ").append(model).append("\n");
        sb.append("Brand: ").append(brand).append("\n");
        sb.append("Android OS: ").append(androidVersion).append(" (API ").append(sdkVersion).append(")\n");
        sb.append("Screen Resolution: ").append(displayResolution).append("\n");
        sb.append("App Version: ").append(appVersion).append("\n");
        sb.append("Memory: ").append(freeMemoryBytes / (1024 * 1024)).append("MB free / ")
          .append(totalMemoryBytes / (1024 * 1024)).append("MB total");
        return sb.toString();
    }
}
