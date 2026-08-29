# Data minimization: remove all Log.* calls from release builds so that no
# diagnostic output can leak in production. SecureLog also guards on BuildConfig.DEBUG,
# this is a second, build-level defense.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}
