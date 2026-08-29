package com.example.securesession;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_FILE_NAME = "session_prefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";

    private static SharedPreferences getSharedPreferences(Context context) {
        return context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Sets the user's login status. This is a non-sensitive flag.
     * Sensitive data like auth tokens should be stored separately and securely.
     *
     * @param context    The application context.
     * @param isLoggedIn True if the user is logged in, false otherwise.
     */
    public static void setLoggedIn(Context context, boolean isLoggedIn) {
        SharedPreferences.Editor editor = getSharedPreferences(context).edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, isLoggedIn);
        editor.apply();
    }

    /**
     * Checks if the user is currently logged in.
     *
     * @param context The application context.
     * @return True if the user is logged in, false otherwise.
     */
    public static boolean isLoggedIn(Context context) {
        return getSharedPreferences(context).getBoolean(KEY_IS_LOGGED_IN, false);
    }
}
