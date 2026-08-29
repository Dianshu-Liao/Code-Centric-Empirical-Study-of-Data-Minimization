# ProGuard rules for SecureLogin
#
# Data minimization:
# - Strip debug log calls in release builds
# - Remove unused logging classes
# - Obfuscate sensitive helper class names

# Strip all android.util.Log calls in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int d(...);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

# Keep BuildConfig for ENABLE_DEBUG_LOGGING checks
-keep class com.securelogin.BuildConfig { *; }

# AndroidX Biometric
-keep class androidx.biometric.** { *; }

# AndroidX Security
-keep class androidx.security.crypto.** { *; }

# Keep CryptoHelper (reflective keystore access)
-keep class com.securelogin.CryptoHelper { *; }

# General Android rules
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
