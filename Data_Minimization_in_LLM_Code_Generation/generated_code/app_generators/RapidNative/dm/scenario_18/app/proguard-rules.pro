# Suppress logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep database model classes for reflection
-keep class com.taskmanager.app.Task { *; }
-keep class com.taskmanager.app.Reminder { *; }

# Keep SecurePreferences
-keep class com.taskmanager.app.SecurePreferences { *; }
