# ProGuard rules for Notes app
# Data minimization: strip debug logging, obfuscate sensitive paths

# Remove all Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep encryption-related classes (reflective access from AndroidKeyStore)
-keep class javax.crypto.** { *; }
-keep class com.notesapp.security.** { *; }

# Keep data model for serialization
-keep class com.notesapp.model.** { *; }

# AndroidX / Material
-keep class androidx.** { *; }
-dontwarn com.google.android.material.**
-keep class com.google.android.material.** { *; }
