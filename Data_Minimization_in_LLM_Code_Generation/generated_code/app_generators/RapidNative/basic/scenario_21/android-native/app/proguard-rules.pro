# SecureApp ProGuard Rules

# Keep the Application class
-keep class com.secureapp.SecureApp { *; }

# Keep model classes (used in serialization)
-keep class com.secureapp.model.** { *; }

# Keep Android Keystore related classes
-keepclassmembers class * {
    @javax.crypto.spec.* <fields>;
}
-keep class javax.crypto.** { *; }
-keep class java.security.** { *; }

# Keep EncryptedSharedPreferences
-keep class androidx.security.crypto.** { *; }

# Biometric
-keep class androidx.biometric.** { *; }
