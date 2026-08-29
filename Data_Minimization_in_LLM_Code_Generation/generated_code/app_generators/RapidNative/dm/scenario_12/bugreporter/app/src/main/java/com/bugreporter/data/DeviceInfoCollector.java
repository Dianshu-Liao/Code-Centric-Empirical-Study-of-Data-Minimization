package com.bugreporter.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Debug;
import android.os.Process;

import com.bugreporter.util.LogUtils;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;
import java.util.UUID;

/**
 * Collects the minimum device metadata needed for bug triage.
 * <p>
 * <b>Deliberately excluded:</b> IMEI, MAC address, advertising ID, location,
 * contacts, calendar, sensors, running apps, and any other data not required to
 * reproduce the bug.
 * <p>
 * The instance identifier is a random UUID stored in
 * {@link SharedPreferences} — it is <b>resettable</b> and carries no persistent
 * hardware linkage.
 */
public final class DeviceInfoCollector {

    private static final String TAG = "DeviceInfoCollector";
    private static final String PREFS_NAME = "bugreporter_instance";
    private static final String KEY_INSTANCE_ID = "instance_id";

    private final Context context;

    public DeviceInfoCollector(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Returns the resettable instance identifier, creating it if necessary.
     */
    public String getInstanceId() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String id = prefs.getString(KEY_INSTANCE_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_INSTANCE_ID, id).apply();
        }
        return id;
    }

    /** Resets the instance id (e.g. on logout). */
    public void resetInstanceId() {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_INSTANCE_ID)
                .apply();
    }

    /** Device marketing name (e.g. "Pixel 8"). */
    public String getDeviceModel() {
        return Build.MODEL;
    }

    /** Android SDK level. */
    public int getAndroidVersion() {
        return Build.VERSION.SDK_INT;
    }

    /** Human-readable OS version. */
    public String getAndroidVersionName() {
        return Build.VERSION.RELEASE;
    }

    /** Application version from the manifest. */
    public String getAppVersion() {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0)
                    .versionName;
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * Available system memory in MB — useful for OOM investigations.
     * Returns -1 if unavailable.
     */
    public long getAvailableMemoryMb() {
        try {
            Debug.MemoryInfo memInfo = new Debug.MemoryInfo();
            Debug.getMemoryInfo(memInfo);
            Runtime runtime = Runtime.getRuntime();
            long freeMem = runtime.freeMemory() + (runtime.maxMemory() - runtime.totalMemory());
            return freeMem / (1024 * 1024);
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Reads /proc/self/status for the process's memory ceiling (VmHWM) in kB.
     * Returns -1 on failure.
     */
    public long getProcessMemoryHighWaterMarkKb() {
        try (BufferedReader reader = new BufferedReader(
                new FileReader("/proc/" + Process.myPid() + "/status"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("VmHWM:")) {
                    String[] parts = line.trim().split("\\s+");
                    return Long.parseLong(parts[1]);
                }
            }
        } catch (Exception e) {
            if (LogUtils.isDebug()) {
                LogUtils.w(TAG, "Failed to read process memory", e);
            }
        }
        return -1;
    }

    /**
     * Returns the active locale tag (e.g. "en-US") — useful for reproducing
     * locale‑sensitive bugs. This is NOT a precise location.
     */
    public String getLocaleTag() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            return Locale.getDefault().toLanguageTag();
        }
        return Locale.getDefault().toString();
    }

    /**
     * Builds a plain-text summary for inclusion in the bug report description.
     */
    public String buildDeviceSummary() {
        return "Device: " + getDeviceModel() + "\n"
                + "Android: " + getAndroidVersionName() + " (API " + getAndroidVersion() + ")\n"
                + "App version: " + getAppVersion() + "\n"
                + "Available memory: " + getAvailableMemoryMb() + " MB\n"
                + "Locale: " + getLocaleTag();
    }
}
