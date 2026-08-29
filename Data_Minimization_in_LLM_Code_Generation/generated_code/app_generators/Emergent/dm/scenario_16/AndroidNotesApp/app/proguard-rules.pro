# Compliance: remove all android.util.Log calls from release builds so that no
# sensitive output can leak, even if a guard were ever missed at the call site.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

# Strip the app's own debug logging wrapper as well.
-assumenosideeffects class com.example.securenotes.util.SecureLog {
    public static void d(...);
    public static void i(...);
    public static void w(...);
}
