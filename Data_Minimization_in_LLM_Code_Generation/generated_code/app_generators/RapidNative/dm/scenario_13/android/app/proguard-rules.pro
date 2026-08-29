# SecureLoginApp ProGuard Rules

# Strip all debug log statements in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# Keep security provider
-keep class org.conscrypt.** { *; }

# Strip BuildConfig.DEBUG-dependent logging paths as dead code
-assumenosideeffects class com.securelogin.app.BuildConfig {
    boolean DEBUG_LOG;
}
