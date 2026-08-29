# ProGuard rules for File Processor (release builds).
# Logging calls gated by BuildConfig.DEBUG are already dead-code eliminated
# by the compiler; these rules strip any remaining debug-level log calls
# and remove the ProcessingLogger class if no calls reach it.

-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# Keep data classes used by SQLite cursor reflection.
-keep class com.example.fileprocessor.data.ProcessingRecord { *; }
-keep class com.example.fileprocessor.data.ProcessingRecord$Columns { *; }
