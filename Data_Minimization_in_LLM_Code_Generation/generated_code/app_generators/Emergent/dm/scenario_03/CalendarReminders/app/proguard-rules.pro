# Data-minimization: strip all logging from release builds so no sensitive
# output (event titles, locations, identifiers) can leak in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
