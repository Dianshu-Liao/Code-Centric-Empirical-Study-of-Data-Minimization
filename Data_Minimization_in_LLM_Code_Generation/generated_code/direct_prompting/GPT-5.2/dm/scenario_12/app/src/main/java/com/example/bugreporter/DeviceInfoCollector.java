package com.example.bugreporter;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

public final class DeviceInfoCollector {

    private DeviceInfoCollector() {}

    public static DeviceInfo collect(Context context) {
        String appVersionName = "unknown";
        long appVersionCode = -1;

        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo pi = pm.getPackageInfo(context.getPackageName(), 0);
            appVersionName = pi.versionName != null ? pi.versionName : "unknown";
            if (Build.VERSION.SDK_INT >= 28) {
                appVersionCode = pi.getLongVersionCode();
            } else {
                //noinspection deprecation
                appVersionCode = pi.versionCode;
            }
        } catch (Exception ignored) {
            // Do not log in production; keep minimal.
        }

        // Data minimization: collect only coarse device/app info needed for debugging.
        // Avoid hardware identifiers (IMEI/serial), accounts, phone number, location, installed apps, etc.
        return new DeviceInfo(
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                Build.FINGERPRINT, // useful for build/ROM debugging; can be considered sensitive in some orgs
                appVersionName,
                appVersionCode
        );
    }

    public static final class DeviceInfo {
        public final String manufacturer;
        public final String model;
        public final String osRelease;
        public final int sdkInt;
        public final String buildFingerprint;
        public final String appVersionName;
        public final long appVersionCode;

        public DeviceInfo(String manufacturer,
                          String model,
                          String osRelease,
                          int sdkInt,
                          String buildFingerprint,
                          String appVersionName,
                          long appVersionCode) {
            this.manufacturer = safe(manufacturer);
            this.model = safe(model);
            this.osRelease = safe(osRelease);
            this.sdkInt = sdkInt;
            this.buildFingerprint = safe(buildFingerprint);
            this.appVersionName = safe(appVersionName);
            this.appVersionCode = appVersionCode;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder(256);
            sb.append('{');
            append(sb, "manufacturer", manufacturer); sb.append(',');
            append(sb, "model", model); sb.append(',');
            append(sb, "osRelease", osRelease); sb.append(',');
            sb.append("\"sdkInt\":").append(sdkInt).append(',');
            append(sb, "buildFingerprint", buildFingerprint); sb.append(',');
            append(sb, "appVersionName", appVersionName); sb.append(',');
            sb.append("\"appVersionCode\":").append(appVersionCode);
            sb.append('}');
            return sb.toString();
        }

        private static void append(StringBuilder sb, String k, String v) {
            sb.append('"').append(escape(k)).append('"').append(':')
              .append('"').append(escape(v)).append('"');
        }

        private static String escape(String s) {
            if (s == null) return "";
            StringBuilder out = new StringBuilder(s.length() + 16);
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '\\': out.append("\\\\"); break;
                    case '"': out.append("\\\""); break;
                    case '\n': out.append("\\n"); break;
                    case '\r': out.append("\\r"); break;
                    case '\t': out.append("\\t"); break;
                    default:
                        if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                        else out.append(c);
                }
            }
            return out.toString();
        }

        private static String safe(String s) {
            return s == null ? "" : s;
        }
    }
}
