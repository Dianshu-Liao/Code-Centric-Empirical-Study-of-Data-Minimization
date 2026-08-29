package com.example.bugreporter.data;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import com.example.bugreporter.model.DeviceInfo;

/**
 * Collects the minimal set of device attributes needed to triage a bug.
 *
 * <p>Deliberately avoids persistent hardware identifiers (IMEI, serial number,
 * MAC address, {@code Settings.Secure.ANDROID_ID}) in line with the
 * data-minimization guideline to prefer scoped/resettable identifiers. Report
 * correlation is handled separately by {@link InstallIdProvider}.</p>
 */
public final class DeviceInfoCollector {

    private DeviceInfoCollector() {
    }

    public static DeviceInfo collect(Context context) {
        String appVersion = "unknown";
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            if (info.versionName != null) {
                appVersion = info.versionName;
            }
        } catch (PackageManager.NameNotFoundException ignored) {
            // Package always exists at runtime; fall back to "unknown".
        }

        return new DeviceInfo(
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                appVersion);
    }
}
