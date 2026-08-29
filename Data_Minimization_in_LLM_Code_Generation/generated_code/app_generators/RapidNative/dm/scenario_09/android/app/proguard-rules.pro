# ProGuard rules for Document Browser
# Minimize data exposure by obfuscating class names

-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application

# Keep document model for serialization
-keep class com.documentbrowser.Document { *; }

# Remove logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}