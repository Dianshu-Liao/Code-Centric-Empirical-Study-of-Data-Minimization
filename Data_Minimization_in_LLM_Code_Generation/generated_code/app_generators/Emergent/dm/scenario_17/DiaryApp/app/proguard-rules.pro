# Data-minimization: strip all logging from release builds so that no user text,
# mood data, or identifiers can leak through logcat in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(...);
}

# Keep the SecureLog wrapper methods removable as well.
-assumenosideeffects class com.example.diary.util.SecureLog {
    public static *** d(...);
    public static *** w(...);
    public static *** e(...);
}
