# Data minimization: remove non-essential logging in release builds so no
# potentially sensitive output is emitted in production.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
-assumenosideeffects class com.example.financedashboard.util.SecureLog {
    public static void d(...);
    public static void i(...);
}
