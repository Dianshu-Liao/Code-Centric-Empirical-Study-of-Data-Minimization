package com.bugreport.app.util;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import com.bugreport.app.model.BugReport;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;

/**
 * Collects comprehensive device, OS, and environment information
 * and populates it into a BugReport object.
 */
public final class DeviceInfoHelper {

    private DeviceInfoHelper() {
        // utility class – prevent instantiation
    }

    /**
     * Populates all device-related fields on the provided report object.
     */
    public static void populateDeviceInfo(Context context, BugReport report) {
        report.setDeviceManufacturer(Build.MANUFACTURER);
        report.setDeviceModel(Build.MODEL);
        report.setDeviceCodename(Build.DEVICE);
        report.setAndroidVersion(Build.VERSION.RELEASE);
        report.setAndroidSdk(Build.VERSION.SDK_INT);

        populateAppVersion(context, report);
        populateScreenInfo(context, report);
        populateMemoryInfo(context, report);
        populateStorageInfo(report);
        populateNetworkInfo(context, report);
        populateBatteryInfo(context, report);
        report.setLocale(Locale.getDefault().toString());
        report.setTimestamp(System.currentTimeMillis());
    }

    // ── App version ────────────────────────────────────────────

    private static void populateAppVersion(Context context, BugReport report) {
        try {
            PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            report.setAppVersionName(pi.versionName != null ? pi.versionName : "unknown");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                report.setAppVersionCode((int) pi.getLongVersionCode());
            } else {
                report.setAppVersionCode(pi.versionCode);
            }
        } catch (PackageManager.NameNotFoundException e) {
            report.setAppVersionName("unknown");
            report.setAppVersionCode(-1);
        }
    }

    // ── Screen information ──────────────────────────────────────

    private static void populateScreenInfo(Context context, BugReport report) {
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null) {
            DisplayMetrics metrics = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(metrics);
            report.setScreenResolution(metrics.widthPixels + "x" + metrics.heightPixels);
            report.setScreenDensity(metrics.densityDpi + "dpi (" + metrics.density + "x)");
        }
    }

    // ── Memory ──────────────────────────────────────────────────

    private static void populateMemoryInfo(Context context, BugReport report) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            report.setAvailableMemoryMb(mi.availMem / (1024 * 1024));
            report.setTotalMemoryMb(mi.totalMem / (1024 * 1024));
        }
    }

    // ── Storage ─────────────────────────────────────────────────

    private static void populateStorageInfo(BugReport report) {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            long blockSize = stat.getBlockSizeLong();
            long availableBlocks = stat.getAvailableBlocksLong();
            report.setAvailableStorageMb((blockSize * availableBlocks) / (1024 * 1024));
        } catch (Exception e) {
            report.setAvailableStorageMb(-1);
        }
    }

    // ── Network ─────────────────────────────────────────────────

    private static void populateNetworkInfo(Context context, BugReport report) {
        ConnectivityManager cm = (ConnectivityManager)
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            report.setNetworkType("unknown");
            report.setConnectedToWifi(false);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network activeNetwork = cm.getActiveNetwork();
            if (activeNetwork == null) {
                report.setNetworkType("none");
                report.setConnectedToWifi(false);
                return;
            }
            NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
            if (caps != null) {
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    report.setNetworkType("WiFi");
                    report.setConnectedToWifi(true);
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    report.setNetworkType("Cellular");
                    report.setConnectedToWifi(false);
                } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                    report.setNetworkType("Ethernet");
                    report.setConnectedToWifi(false);
                } else {
                    report.setNetworkType("other");
                    report.setConnectedToWifi(false);
                }
                return;
            }
        }

        // Fallback for older APIs
        NetworkInfo activeInfo = cm.getActiveNetworkInfo();
        if (activeInfo != null && activeInfo.isConnected()) {
            report.setNetworkType(activeInfo.getTypeName());
            report.setConnectedToWifi(
                    activeInfo.getType() == ConnectivityManager.TYPE_WIFI);
        } else {
            report.setNetworkType("none");
            report.setConnectedToWifi(false);
        }
    }

    // ── Battery ─────────────────────────────────────────────────

    private static void populateBatteryInfo(Context context, BugReport report) {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, filter);
        if (batteryStatus != null) {
            int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level >= 0 && scale > 0) {
                report.setBatteryLevel((level * 100) / scale);
            } else {
                report.setBatteryLevel(-1);
            }

            int plugged = batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1);
            report.setCharging(
                    plugged == BatteryManager.BATTERY_PLUGGED_AC
                            || plugged == BatteryManager.BATTERY_PLUGGED_USB
                            || plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS);
        }
    }

    // ── Logcat snippet ──────────────────────────────────────────

    /**
     * Captures the last {@code lineCount} lines of logcat output.
     * <p>
     * Requires READ_LOGS permission on most devices (signature-level on Android 4.1+).
     * Use as a best-effort extra; returns {@code null} on failure.
     */
    public static String captureLogcat(int lineCount) {
        StringBuilder sb = new StringBuilder();
        try {
            Process process = Runtime.getRuntime().exec(
                    new String[]{"logcat", "-t", String.valueOf(lineCount), "-d"});
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();
            process.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }
}
