# Release-build ProGuard rules.
# Strip verbose/debug logging from release APKs so any accidental sensitive
# log output cannot leak into production logcat.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}

# Keep the standard entry points.
-keep class com.example.importcontacts.MainActivity { *; }
