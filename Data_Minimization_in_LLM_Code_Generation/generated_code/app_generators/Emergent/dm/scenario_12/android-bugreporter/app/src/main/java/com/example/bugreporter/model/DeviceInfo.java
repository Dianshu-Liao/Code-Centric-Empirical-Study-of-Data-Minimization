package com.example.bugreporter.model;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Minimal, non-identifying device metadata attached to a bug report.
 *
 * <p>Only fields strictly useful for triaging a bug are collected:
 * manufacturer, model, OS version and app version. No hardware identifiers
 * (IMEI, serial, MAC, Android ID) are gathered.</p>
 */
public final class DeviceInfo {

    public final String manufacturer;
    public final String model;
    public final String osVersion;
    public final int sdkInt;
    public final String appVersion;

    public DeviceInfo(String manufacturer,
                      String model,
                      String osVersion,
                      int sdkInt,
                      String appVersion) {
        this.manufacturer = manufacturer;
        this.model = model;
        this.osVersion = osVersion;
        this.sdkInt = sdkInt;
        this.appVersion = appVersion;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("manufacturer", manufacturer);
        json.put("model", model);
        json.put("os_version", osVersion);
        json.put("sdk_int", sdkInt);
        json.put("app_version", appVersion);
        return json;
    }
}
