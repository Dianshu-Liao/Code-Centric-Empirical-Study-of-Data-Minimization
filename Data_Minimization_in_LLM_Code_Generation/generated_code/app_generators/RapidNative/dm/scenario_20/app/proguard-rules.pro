# Secure Notes — ProGuard rules
# Strip debug logging in release builds

# Remove all Log.d / Log.v calls in release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}

# Keep encryption-related classes (reflective access by KeyStore)
-keep class javax.crypto.** { *; }
-keep class com.android.org.conscrypt.** { *; }

# Keep our model classes for database cursor mapping
-keep class com.securenotes.app.Note { *; }
-keep class com.securenotes.app.Note$Builder { *; }
