# AuthApp ProGuard rules
# Keep BuildConfig for debug log toggling
-keep class com.example.authapp.BuildConfig { *; }

# Keep AuthManager logging intact for crash diagnostics
-keep class com.example.authapp.AuthManager { *; }

# General Android rules
-keepattributes Signature
-keepattributes *Annotation*
