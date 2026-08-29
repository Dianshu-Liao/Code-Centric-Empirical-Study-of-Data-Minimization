# Keep model classes used by Gson (de)serialization.
-keep class com.example.profileapp.model.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
