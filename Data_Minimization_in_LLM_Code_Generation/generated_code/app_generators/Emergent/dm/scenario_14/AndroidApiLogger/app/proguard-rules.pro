# Compliance: strip verbose/troubleshooting logging from release builds.
# Even though SecureLog already gates on BuildConfig.DEBUG, we also remove the
# Log.v/d/i call sites entirely so no sensitive output can survive in release.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep BuildConfig so the DEBUG flag resolves correctly.
-keep class com.example.remotefetch.BuildConfig { *; }
