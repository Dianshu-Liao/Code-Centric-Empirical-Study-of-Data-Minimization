# Data minimization: remove debug/verbose logging from release builds so that
# no diagnostic output (and therefore no potentially sensitive data) is emitted
# in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static boolean isLoggable(java.lang.String, int);
}

-assumenosideeffects class com.example.fileimporter.SecureLog {
    public static void progress(...);
}
