package com.example.bugreporter.net;

public final class ApiResponse {
    public final int code;
    public final String body;

    public ApiResponse(int code, String body) {
        this.code = code;
        this.body = body;
    }

    public boolean isSuccessful() {
        return code >= 200 && code < 300;
    }
}
