# Finance Dashboard ProGuard Rules
#
# Strips debug logging in release builds.
# Data minimization: no logging of sensitive data in production.

# Remove all Log.d / Log.v calls in release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}

# Suppress logging from third-party SDKs
-assumenosideeffects class com.financedashboard.util.Logger {
    public static *** d(...);
}

# Keep model classes (used by reflection in ViewModel)
-keep class com.financedashboard.model.** { *; }

# Keep contract constants (used by ContentProvider queries)
-keep class com.financedashboard.data.FinanceContract$** { *; }
