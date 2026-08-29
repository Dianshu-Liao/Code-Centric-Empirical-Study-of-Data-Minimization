# Strip Log.* calls in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep the BuildConfig class so BuildConfig.DEBUG remains accessible
-keep class com.example.draftsapp.BuildConfig { *; }
