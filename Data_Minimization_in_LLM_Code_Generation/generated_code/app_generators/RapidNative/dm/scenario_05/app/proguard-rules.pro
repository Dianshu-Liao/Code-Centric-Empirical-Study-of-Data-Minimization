# Retain CircleImageView for reflection-free usage
-keep class de.hdodenhof.circleimageview.** { *; }

# Strip logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
