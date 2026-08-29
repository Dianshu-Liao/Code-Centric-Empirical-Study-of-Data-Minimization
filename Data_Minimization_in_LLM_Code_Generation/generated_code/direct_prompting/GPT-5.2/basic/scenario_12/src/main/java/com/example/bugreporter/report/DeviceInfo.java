package com.example.bugreporter.report;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import com.example.bugreporter.BuildConfig;
import com.example.bugreporter.util.Json;

import java.util.Locale;
import java.util.TimeZone;

public final class DeviceInfo {
    public String manufacturer;
    public String model;
    public String brand;
    public String device;
    public String product;

    public int sdkInt;
    public String release;
    public String incremental;

    public String appId;
    public String appVersionName;
    public long appVersionCode;

    public String locale;
    public String timezone;

    public String androidId;

    public static DeviceInfo collect(Context context) {
        DeviceInfo d = new DeviceInfo();

        d.manufacturer = Build.MANUFACTURER;
        d.model = Build.MODEL;
        d.brand = Build.BRAND;
        d.device = Build.DEVICE;
        d.product = Build.PRODUCT;

        d.sdkInt = Build.VERSION.SDK_INT;
        d.release = Build.VERSION.RELEASE;
        d.incremental = Build.VERSION.INCREMENTAL;

        d.appId = BuildConfig.APPLICATION_ID;

        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo pi = pm.getPackageInfo(context.getPackageName(), 0);
            d.appVersionName = pi.versionName;
            if (Build.VERSION.SDK_INT >= 28) {
                d.appVersionCode = pi.getLongVersionCode();
            } else {
                //noinspection deprecation
                d.appVersionCode = pi.versionCode;
            }
        } catch (Exception e) {
            d.appVersionName = BuildConfig.VERSION_NAME;
            d.appVersionCode = BuildConfig.VERSION_CODE;
        }

        d.locale = Locale.getDefault().toLanguageTag();
        d.timezone = TimeZone.getDefault().getID();

        try {
            d.androidId = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        } catch (Exception e) {
            d.androidId = null;
        }

        return d;
    }

    public String toJsonObject() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"manufacturer\":").append(Json.q(manufacturer)).append(",");
        sb.append("\"model\":").append(Json.q(model)).append(",");
        sb.append("\"brand\":").append(Json.q(brand)).append(",");
        sb.append("\"device\":").append(Json.q(device)).append(",");
        sb.append("\"product\":").append(Json.q(product)).append(",");
        sb.append("\"sdkInt\":").append(sdkInt).append(",");
        sb.append("\"release\":").append(Json.q(release)).append(",");
        sb.append("\"incremental\":").append(Json.q(incremental)).append(",");
        sb.append("\"appId\":").append(Json.q(appId)).append(",");
        sb.append("\"appVersionName\":").append(Json.q(appVersionName)).append(",");
        sb.append("\"appVersionCode\":").append(appVersionCode).append(",");
        sb.append("\"locale\":").append(Json.q(locale)).append(",");
        sb.append("\"timezone\":").append(Json.q(timezone)).append(",");
        sb.append("\"androidId\":").append(Json.q(androidId));
        sb.append("}");
        return sb.toString();
    }
}
