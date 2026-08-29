# Keep model classes used by Gson for (de)serialization
-keep class com.example.tokenapp.network.model.** { *; }

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepattributes Signature
-keepattributes *Annotation*
