# Retain AndroidKeyStore-backed provider (reflection used internally)
-keep class android.security.keystore.** { *; }

# Strip all logging in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
