package com.example.loginapp.auth;

import com.example.loginapp.model.User;

/**
 * Callback used to deliver the asynchronous result of an authentication attempt.
 */
public interface AuthCallback {

    /**
     * Invoked on the main thread when authentication succeeds.
     */
    void onSuccess(User user);

    /**
     * Invoked on the main thread when authentication fails.
     */
    void onFailure(AuthException exception);
}
