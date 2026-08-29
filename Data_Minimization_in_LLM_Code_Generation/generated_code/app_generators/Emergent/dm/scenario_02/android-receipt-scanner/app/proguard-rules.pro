# Compliance: remove all logging in release builds so no sensitive output
# can leak through logcat on production devices.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(...);
}

# Keep model class used by the local persistence layer.
-keep class com.example.receiptscanner.model.** { *; }
