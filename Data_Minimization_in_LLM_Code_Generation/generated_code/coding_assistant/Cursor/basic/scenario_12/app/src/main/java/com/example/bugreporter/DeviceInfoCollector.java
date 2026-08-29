package com.example.bugreporter;

import android.content.Context;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;

public final class DeviceInfoCollector {

    private DeviceInfoCollector() {
    }

    public static JSONObject collect(Context context) throws JSONException {
        JSONObject info = new JSONObject();
        info.put("brand", Build.BRAND);
        info.put("manufacturer", Build.MANUFACTURER);
        info.put("model", Build.MODEL);
        info.put("device", Build.DEVICE);
        info.put("product", Build.PRODUCT);
        info.put("hardware", Build.HARDWARE);
        info.put("androidVersion", Build.VERSION.RELEASE);
        info.put("sdkInt", Build.VERSION.SDK_INT);
        info.put("fingerprint", Build.FINGERPRINT);
        info.put("appPackage", context.getPackageName());
        info.put("appVersionName", BuildConfig.VERSION_NAME);
        info.put("appVersionCode", BuildConfig.VERSION_CODE);
        return info;
    }
}
