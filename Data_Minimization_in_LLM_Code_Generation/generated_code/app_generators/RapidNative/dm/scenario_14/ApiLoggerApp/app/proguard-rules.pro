# Strip all logging statements in release builds (data minimization compliance)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep only error-level logs for critical failures
-assumenosideeffects class com.example.apilogger.SecureLogger {
    public static void verbose(...);
    public static void debug(...);
    public static void info(...);
}

# Remove BuildConfig.DEBUG conditional blocks when false
-assumenosideeffects class com.example.apilogger.BuildConfig {
    static boolean ENABLE_NETWORK_LOGGING;
    static boolean ENABLE_PII_LOGGING;
}

# Keep Gson serialization classes
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.apilogger.model.** { *; }

# Keep OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
