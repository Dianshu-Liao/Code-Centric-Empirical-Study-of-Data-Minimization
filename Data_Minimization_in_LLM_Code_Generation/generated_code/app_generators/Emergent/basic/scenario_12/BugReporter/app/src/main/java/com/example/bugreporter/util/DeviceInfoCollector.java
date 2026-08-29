package com.example.bugreporter.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Locale;

import com.example.bugreporter.model.DeviceInfo;

/**
 * Collects a snapshot of the device and app build environment.
 */
public final class DeviceInfoCollector {

    private DeviceInfoCollector() {
        // no instances
    }

    public static DeviceInfo collect(Context context) {
        String appVersionName = "unknown";
        int appVersionCode = 0;

        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info = pm.getPackageInfo(context.getPackageName(), 0);
            appVersionName = info.versionName != null ? info.versionName : "unknown";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                appVersionCode = (int) info.getLongVersionCode();
            } else {
                //noinspection deprecation
                appVersionCode = info.versionCode;
            }
        } catch (PackageManager.NameNotFoundException ignored) {
            // Fall back to defaults.
        }

        Locale locale = Locale.getDefault();

        return new DeviceInfo(
                Build.MANUFACTURER,
                Build.BRAND,
                Build.MODEL,
                Build.DEVICE,
                Build.PRODUCT,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                appVersionName,
                appVersionCode,
                locale.toString()
        );
    }
}
