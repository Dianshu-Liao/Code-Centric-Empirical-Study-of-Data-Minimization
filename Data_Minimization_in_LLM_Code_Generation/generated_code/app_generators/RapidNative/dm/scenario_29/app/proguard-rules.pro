# Suppress verbose logging in release builds.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep BuildConfig for debug-only guards (stripped by minify anyway when false).
-keep class com.otpverifier.BuildConfig { *; }

# Keep data model used by RecyclerView adapter.
-keep class com.otpverifier.data.OTPVerificationManager$OTPEntry { *; }
