package com.example.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import com.example.BuildConfig;

import java.util.UUID;

/**
 * Utility for gathering non-sensitive device info following Data Minimization guidelines.
 * Replaces persistent hardware IDs (IMEI, MAC, Serial) with a scoped, resettable app installation ID.
 */
public class DeviceUtils {

    private static final String PREF_NAME = "bug_reporter_prefs";
    private static final String KEY_SCOPED_ID = "scoped_installation_id";

    private DeviceUtils() {
        // Utility class
    }

    /**
     * Gets or creates a scoped, resettable installation UUID.
     * Prevents long-term device tracking while allowing request grouping for a single app installation.
     */
    public static synchronized String getScopedInstallationId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String scopedId = prefs.getString(KEY_SCOPED_ID, null);

        if (scopedId == null || scopedId.trim().isEmpty()) {
            scopedId = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_SCOPED_ID, scopedId).apply();
        }

        return scopedId;
    }

    /**
     * Resets the scoped installation identifier to grant the user complete tracking control.
     */
    public static synchronized void resetScopedInstallationId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_SCOPED_ID).apply();
    }

    /**
     * Returns the non-sensitive Android OS release version (e.g. "14", "13").
     */
    public static String getOsVersion() {
        return Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "Android " + Build.VERSION.SDK_INT;
    }

    /**
     * Returns the device model (e.g. "Pixel 8").
     */
    public static String getDeviceModel() {
        return Build.MODEL != null ? Build.MODEL : "Unknown Model";
    }

    /**
     * Returns the device manufacturer/brand (e.g. "Google").
     */
    public static String getDeviceBrand() {
        return Build.MANUFACTURER != null ? Build.MANUFACTURER : "Unknown Brand";
    }

    /**
     * Returns the current application version name.
     */
    public static String getAppVersion(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info = pm.getPackageInfo(context.getPackageName(), 0);
            return info.versionName != null ? info.versionName : "1.0.0";
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0.0";
        }
    }
}
