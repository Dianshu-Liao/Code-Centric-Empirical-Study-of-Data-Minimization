package com.example.bugreporter.network;

/**
 * Result of a bug report submission attempt.
 */
public class SubmissionResult {

    public final boolean success;
    public final int httpStatusCode;
    public final String message;

    private SubmissionResult(boolean success, int httpStatusCode, String message) {
        this.success = success;
        this.httpStatusCode = httpStatusCode;
        this.message = message;
    }

    public static SubmissionResult success(int httpStatusCode, String message) {
        return new SubmissionResult(true, httpStatusCode, message);
    }

    public static SubmissionResult failure(int httpStatusCode, String message) {
        return new SubmissionResult(false, httpStatusCode, message);
    }
}
