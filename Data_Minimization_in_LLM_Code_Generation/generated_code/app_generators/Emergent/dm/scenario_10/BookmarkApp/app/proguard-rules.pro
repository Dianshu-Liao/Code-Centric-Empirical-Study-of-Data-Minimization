# Data minimization: keep model fields used via reflection-free JSON only.
# Logging is compiled out via BuildConfig.DEBUG guards; R8 removes dead branches.
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
