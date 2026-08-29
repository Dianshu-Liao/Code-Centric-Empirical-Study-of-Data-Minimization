# ProGuard rules for a release build.
# This file is referenced by the build.gradle file.

# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in build.gradle.
# You can edit this file to add custom rules.

# If you use reflection, you might need to keep the names of the classes
# and members that you want to access.
-keep class com.example.bookmarkapp.model.** { *; }

# This rule is important for data minimization:
# It removes logging statements from release builds.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
