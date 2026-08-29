# Gson serialization — keep model classes
-keepattributes Signature
-keepattributes *Annotation*

-keep class com.profileapp.sessionmanager.models.** { *; }
-keep class com.profileapp.sessionmanager.storage.** { *; }

# Gson specific
-keepclassmembers class com.profileapp.sessionmanager.models.** {
    <fields>;
}

-dontwarn com.google.errorprone.annotations.**
