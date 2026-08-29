# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the Android SDK tools proguard configuration.

-keepattributes Signature
-keepattributes *Annotation*

# Keep Contact model for reflection
-keep class com.example.contactpicker.Contact { *; }
