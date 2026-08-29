package com.example.network;

public interface BugReportCallback {
    void onSuccess(String responseMessage);
    void onError(String errorMessage);
}
