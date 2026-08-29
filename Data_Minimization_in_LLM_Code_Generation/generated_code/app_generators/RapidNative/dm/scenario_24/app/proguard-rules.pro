# ProGuard rules for BiometricAuth
# Strip all debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep BuildConfig so DEBUG_LOG field remains accessible
-keep class com.example.biometricauth.BuildConfig { *; }

# Keep biometric and crypto classes
-keep class androidx.biometric.** { *; }
-keep class javax.crypto.** { *; }
-keep class java.security.** { *; }
