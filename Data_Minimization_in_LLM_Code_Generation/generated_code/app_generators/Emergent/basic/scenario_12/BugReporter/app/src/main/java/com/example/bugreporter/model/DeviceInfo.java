package com.example.bugreporter.model;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Immutable snapshot of the device / build environment attached to every bug report.
 */
public class DeviceInfo {

    public final String manufacturer;
    public final String brand;
    public final String model;
    public final String device;
    public final String product;
    public final String androidVersion;
    public final int sdkInt;
    public final String appVersionName;
    public final int appVersionCode;
    public final String locale;

    public DeviceInfo(String manufacturer,
                      String brand,
                      String model,
                      String device,
                      String product,
                      String androidVersion,
                      int sdkInt,
                      String appVersionName,
                      int appVersionCode,
                      String locale) {
        this.manufacturer = manufacturer;
        this.brand = brand;
        this.model = model;
        this.device = device;
        this.product = product;
        this.androidVersion = androidVersion;
        this.sdkInt = sdkInt;
        this.appVersionName = appVersionName;
        this.appVersionCode = appVersionCode;
        this.locale = locale;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("manufacturer", manufacturer);
        json.put("brand", brand);
        json.put("model", model);
        json.put("device", device);
        json.put("product", product);
        json.put("androidVersion", androidVersion);
        json.put("sdkInt", sdkInt);
        json.put("appVersionName", appVersionName);
        json.put("appVersionCode", appVersionCode);
        json.put("locale", locale);
        return json;
    }
}
