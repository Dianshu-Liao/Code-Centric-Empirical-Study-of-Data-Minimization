# Strip verbose/debug/info logging from release builds so no sensitive
# data (contact names, numbers, identifiers) can leak via logcat even
# if a stray Log.* call bypasses the BuildConfig.DEBUG guard.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
