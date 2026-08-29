# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the SDK tools.

# Keep the TokenManager and ApiService classes
-keep class com.example.tokenapp.TokenManager { *; }
-keep class com.example.tokenapp.ApiService { *; }
