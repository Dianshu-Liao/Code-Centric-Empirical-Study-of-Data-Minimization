# Data-minimization: strip debug/verbose/info logging from release builds so no
# sensitive runtime data can leak through logcat in production.
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
    public static boolean isLoggable(...);
}
