# Data-minimization: remove all android.util.Log calls from release builds so that
# no sensitive output can be emitted in production, even if a guard is missed.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
