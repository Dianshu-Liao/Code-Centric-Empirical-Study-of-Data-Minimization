package com.example;

public class ApiResponse {
    private final boolean success;
    private final int statusCode;
    private final String body;
    private final String errorMessage;

    public ApiResponse(boolean success, int statusCode, String body, String errorMessage) {
        this.success = success;
        this.statusCode = statusCode;
        this.body = body;
        this.errorMessage = errorMessage;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getBody() {
        return body;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
