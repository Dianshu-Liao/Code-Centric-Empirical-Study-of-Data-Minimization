# Data-minimization: strip all logging in release builds so that no diagnostic
# output (including authentication-failure reasons) can leak in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# Also strip the app's own logging wrapper entry points in release.
-assumenosideeffects class com.example.securelogin.util.SecureLog {
    public static void d(...);
    public static void authFailure(...);
}
