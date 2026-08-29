# ProGuard rules for SecureProfile
# Ensure sensitive data handling classes are not tampered with

# Keep encryption-related classes
-keep class com.example.secureprofile.CryptoManager { *; }
-keep class com.example.secureprofile.SecureStorageManager { *; }
-keep class com.example.secureprofile.TokenManager { *; }
-keep class com.example.secureprofile.ProfileManager { *; }
-keep class com.example.secureprofile.SessionManager { *; }

# Keep AndroidKeyStore interaction intact
-keepclassmembers class * {
    @javax.crypto.spec.* <fields>;
}

# Strip logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
