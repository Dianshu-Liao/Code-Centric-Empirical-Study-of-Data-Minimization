# Data minimization: remove all Log.* calls from release builds so that no
# diagnostic output (including anything that could contain sensitive material)
# is emitted in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(...);
}
