package com.example.biometriclogin;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREFS = "session_prefs";
    private static final String KEY_SIGNED_IN = "signed_in";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return prefs.getBoolean(KEY_SIGNED_IN, false);
    }

    public void setSignedIn(boolean signedIn) {
        prefs.edit().putBoolean(KEY_SIGNED_IN, signedIn).apply();
    }
}
