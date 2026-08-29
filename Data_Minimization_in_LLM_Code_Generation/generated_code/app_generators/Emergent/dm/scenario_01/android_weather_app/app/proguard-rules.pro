# Data-minimization: guarantee that verbose/debug logging is removed from
# release binaries so no sensitive runtime data is ever emitted in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static boolean isLoggable(java.lang.String, int);
}
