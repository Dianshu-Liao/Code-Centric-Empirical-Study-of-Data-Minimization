# Data-minimization: strip all android.util.Log calls from release builds so
# that no diagnostic output (which could contain user input) is emitted in
# production. Debug builds are unaffected.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static boolean isLoggable(java.lang.String, int);
}
