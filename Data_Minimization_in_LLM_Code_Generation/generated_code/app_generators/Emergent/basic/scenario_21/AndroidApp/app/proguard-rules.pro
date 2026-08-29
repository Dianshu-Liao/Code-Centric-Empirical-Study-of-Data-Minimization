# Keep default optimizations; nothing app-specific required.
# Avoid stripping the Jetpack Security Tink providers.
-keep class com.google.crypto.tink.** { *; }
