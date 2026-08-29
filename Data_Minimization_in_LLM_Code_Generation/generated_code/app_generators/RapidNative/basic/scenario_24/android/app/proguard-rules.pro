# Add project specific ProGuard rules here.
-keepattributes Signature
-keepattributes *Annotation*

# Keep biometric classes
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**
