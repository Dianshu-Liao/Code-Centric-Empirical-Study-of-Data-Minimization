# Data minimization: strip all Log.v / Log.d / Log.i calls from release builds so
# no diagnostic output (which could contain user file names) survives in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
