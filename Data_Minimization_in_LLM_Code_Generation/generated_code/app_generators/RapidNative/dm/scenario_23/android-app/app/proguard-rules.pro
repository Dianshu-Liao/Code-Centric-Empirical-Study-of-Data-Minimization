# ProGuard rules for Payment Biometric App
# Keep biometric and crypto classes
-keep class com.paymentapp.biometric.** { *; }
-keep class com.paymentapp.model.** { *; }

# Suppress logging in release builds
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
