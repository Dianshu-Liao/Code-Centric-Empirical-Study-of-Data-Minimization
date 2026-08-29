package com.example.apilogger;

public interface Callback<T> {
    void onSuccess(T data);

    void onError(String message);
}
