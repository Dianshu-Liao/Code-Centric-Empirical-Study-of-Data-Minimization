# Data-minimization: guarantee no debug logging survives into release builds.
# Combined with BuildConfig.DEBUG guards in com.example.bugreporter.util.Logger,
# R8 removes these calls entirely from the release artifact.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
}
