package com.example.bugreporter;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class DeviceInfoCollector {

    private final Context appContext;

    public DeviceInfoCollector(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @NonNull
    public Map<String, String> collect() {
        Map<String, String> data = new HashMap<>();
        data.put("manufacturer", safe(Build.MANUFACTURER));
        data.put("model", safe(Build.MODEL));
        data.put("device", safe(Build.DEVICE));
        data.put("osVersion", safe(Build.VERSION.RELEASE));
        data.put("sdkInt", String.valueOf(Build.VERSION.SDK_INT));
        data.put("locale", Locale.getDefault().toLanguageTag());
        data.put("appVersion", getAppVersion());
        return data;
    }

    @NonNull
    private String getAppVersion() {
        try {
            PackageInfo info = appContext.getPackageManager().getPackageInfo(appContext.getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
            return "";
        }
    }

    @NonNull
    private String safe(String value) {
        return value == null ? "" : value;
    }
}
