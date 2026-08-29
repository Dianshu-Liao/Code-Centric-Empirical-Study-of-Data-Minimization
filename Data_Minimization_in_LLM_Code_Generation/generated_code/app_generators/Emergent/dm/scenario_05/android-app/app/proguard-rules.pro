# Keep default optimizations. Log calls are guarded by BuildConfig.DEBUG and
# will be stripped by R8 in release builds via the assumenosideeffects rule
# on android.util.Log.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
