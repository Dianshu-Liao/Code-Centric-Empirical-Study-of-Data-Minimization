# Data minimization: remove all debug/verbose logging from release binaries so
# no sensitive draft content can leak into logcat in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
