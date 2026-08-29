# ProGuard rules for SecureApiClient
# ---
# Keep AndroidX Security Crypto classes so EncryptedSharedPreferences
# can reflectively construct master keys at runtime.
-keep class androidx.security.crypto.** { *; }

# Strip all Log.d / Log.v calls in release builds.
# (BuildConfig.LOG_ENABLED gate is a compile-time constant, so
#  dead-code elimination removes the guarded blocks automatically
#  when it is false.  This rule is defence-in-depth.)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Retain BuildConfig so the LOG_ENABLED field is available.
-keep class com.secureapi.app.BuildConfig { *; }
