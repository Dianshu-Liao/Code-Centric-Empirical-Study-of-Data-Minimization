# Release hardening for data minimization.

# Remove all android.util.Log calls from release builds so that no diagnostic
# output (which could contain user/device data) is emitted in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(java.lang.String, int);
}
