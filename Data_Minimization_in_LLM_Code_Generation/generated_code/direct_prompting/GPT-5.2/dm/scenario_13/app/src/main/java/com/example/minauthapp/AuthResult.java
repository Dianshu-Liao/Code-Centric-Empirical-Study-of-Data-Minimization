package com.example.minauthapp;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class AuthResult {
    private final boolean success;
    @Nullable
    private final AuthFailureReason failureReason;

    private AuthResult(boolean success, @Nullable AuthFailureReason failureReason) {
        this.success = success;
        this.failureReason = failureReason;
    }

    @NonNull
    public static AuthResult success() {
        return new AuthResult(true, null);
    }

    @NonNull
    public static AuthResult failure(@NonNull AuthFailureReason reason) {
        return new AuthResult(false, reason);
    }

    public boolean isSuccess() {
        return success;
    }

    @NonNull
    public AuthFailureReason getFailureReason() {
        return failureReason != null ? failureReason : AuthFailureReason.UNKNOWN;
    }
}
