package com.example.remotefetch.network;

/**
 * Immutable value holder for the outcome of an API call.
 * Carries only what the UI needs: HTTP status, body, and an optional error.
 */
public final class ApiResult {

    public final int httpStatus;
    public final String body;
    public final String error;

    private ApiResult(int httpStatus, String body, String error) {
        this.httpStatus = httpStatus;
        this.body = body;
        this.error = error;
    }

    public static ApiResult success(int status, String body) {
        return new ApiResult(status, body, null);
    }

    public static ApiResult failure(String error) {
        return new ApiResult(-1, null, error);
    }

    public boolean isSuccess() {
        return error == null && httpStatus >= 200 && httpStatus < 300;
    }
}
