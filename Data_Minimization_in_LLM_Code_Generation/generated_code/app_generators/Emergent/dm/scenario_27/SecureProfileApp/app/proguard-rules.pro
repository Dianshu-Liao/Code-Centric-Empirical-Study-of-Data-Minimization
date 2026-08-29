# Data minimization: remove verbose/debug logging from release builds so that
# no sensitive output can leak in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep model classes used via reflection-free paths (defensive, harmless).
-keep class com.example.secureprofile.model.** { *; }
