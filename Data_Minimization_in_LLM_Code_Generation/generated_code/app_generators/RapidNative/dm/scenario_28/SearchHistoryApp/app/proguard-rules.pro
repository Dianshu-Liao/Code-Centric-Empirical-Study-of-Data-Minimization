# ProGuard rules for SearchHistoryApp
# Remove logging statements in release builds
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
