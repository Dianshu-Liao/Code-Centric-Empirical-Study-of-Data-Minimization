# Remove all android.util.Log calls from release builds so that no sensitive
# output can leak in production, regardless of BuildConfig.DEBUG checks.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(...);
}
