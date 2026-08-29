package com.example.util;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import com.example.model.DeviceInfo;

public class DeviceInfoCollector {

    public static DeviceInfo collectDeviceInfo(Context context) {
        DeviceInfo info = new DeviceInfo();

        info.setManufacturer(Build.MANUFACTURER);
        info.setModel(Build.MODEL);
        info.setBrand(Build.BRAND);
        info.setDevice(Build.DEVICE);
        info.setAndroidVersion(Build.VERSION.RELEASE);
        info.setSdkVersion(Build.VERSION.SDK_INT);

        // App Version
        try {
            PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            info.setAppVersion(pInfo.versionName + " (" + pInfo.versionCode + ")");
        } catch (PackageManager.NameNotFoundException e) {
            info.setAppVersion("Unknown");
        }

        // Display Resolution
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager != null) {
            DisplayMetrics displayMetrics = new DisplayMetrics();
            windowManager.getDefaultDisplay().getMetrics(displayMetrics);
            info.setDisplayResolution(displayMetrics.widthPixels + "x" + displayMetrics.heightPixels + " (" + displayMetrics.densityDpi + " dpi)");
        } else {
            info.setDisplayResolution("Unknown");
        }

        // Memory Status
        ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager != null) {
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            info.setTotalMemoryBytes(memoryInfo.totalMem);
            info.setFreeMemoryBytes(memoryInfo.availMem);
        }

        return info;
    }
}
