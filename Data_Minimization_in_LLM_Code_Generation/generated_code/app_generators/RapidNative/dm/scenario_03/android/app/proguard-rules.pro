# Calendar Reminder ProGuard rules
# Suppress debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# Retain BuildConfig for BuildConfig.DEBUG_LOG guard
-keep class com.calendarreminder.app.BuildConfig { *; }
