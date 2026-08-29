package com.profileapp.sessionmanager;

import android.app.Application;

import com.profileapp.sessionmanager.storage.SessionManager;

public class SessionApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager.getInstance(this);
    }
}
