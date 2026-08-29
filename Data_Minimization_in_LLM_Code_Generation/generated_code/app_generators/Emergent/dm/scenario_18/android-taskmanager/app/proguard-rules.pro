# --- Data-minimization: remove verbose/debug logging from release builds ---
# All app logging funnels through com.example.taskmanager.util.SecureLog, which
# calls android.util.Log. Stripping the low-severity Log methods guarantees no
# debug/info/verbose output (and therefore no accidental sensitive data) ships
# in a release build. Error logging is retained for crash diagnostics only and
# never receives raw user content by contract.
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
    public static boolean isLoggable(...);
}

# Keep line numbers for crash reports while obfuscating everything else.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
