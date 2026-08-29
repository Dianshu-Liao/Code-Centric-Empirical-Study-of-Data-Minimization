package com.example.apilogger;

import android.util.Log;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import okhttp3.Headers;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;

public final class LoggingInterceptor implements Interceptor {

    private static final String TAG = "ApiLogger";
    private static final Charset UTF8 = StandardCharsets.UTF_8;

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();

        long startNs = System.nanoTime();
        logRequest(request);

        Response response;
        try {
            response = chain.proceed(request);
        } catch (Exception e) {
            Log.e(TAG, "HTTP FAILED: " + request.method() + " " + request.url(), e);
            throw e;
        }

        long tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs);
        return logAndRebuildResponse(response, tookMs);
    }

    private void logRequest(Request request) {
        Log.i(TAG, "--> " + request.method() + " " + request.url());

        Headers headers = request.headers();
        for (int i = 0; i < headers.size(); i++) {
            Log.i(TAG, "Header: " + headers.name(i) + ": " + headers.value(i));
        }

        RequestBody body = request.body();
        if (body != null) {
            try {
                Buffer buffer = new Buffer();
                body.writeTo(buffer);
                MediaType contentType = body.contentType();
                Charset charset = contentType != null && contentType.charset(UTF8) != null
                        ? contentType.charset(UTF8)
                        : UTF8;
                String bodyStr = buffer.readString(charset);
                Log.i(TAG, "RequestBody (" + (contentType != null ? contentType : "unknown") + "): " + bodyStr);
            } catch (Exception e) {
                Log.w(TAG, "Could not log request body", e);
            }
        }

        Log.i(TAG, "--> END " + request.method());
    }

    private Response logAndRebuildResponse(Response response, long tookMs) throws IOException {
        Log.i(TAG, "<-- " + response.code() + " " + response.message() + " " + response.request().url()
                + " (" + tookMs + "ms)");

        Headers headers = response.headers();
        for (int i = 0; i < headers.size(); i++) {
            Log.i(TAG, "Header: " + headers.name(i) + ": " + headers.value(i));
        }

        ResponseBody body = response.body();
        if (body == null) {
            Log.i(TAG, "<-- END HTTP (no body)");
            return response;
        }

        MediaType contentType = body.contentType();
        byte[] bytes = body.bytes(); // consume
        String bodyStr;
        try {
            Charset charset = contentType != null && contentType.charset(UTF8) != null
                    ? contentType.charset(UTF8)
                    : UTF8;
            bodyStr = new String(bytes, charset);
        } catch (Exception e) {
            bodyStr = "[binary " + bytes.length + " bytes]";
        }

        int max = 4000;
        if (bodyStr.length() <= max) {
            Log.i(TAG, "Body: " + bodyStr);
        } else {
            Log.i(TAG, "Body (truncated to " + max + " chars): " + bodyStr.substring(0, max));
        }

        Log.i(TAG, "<-- END HTTP (" + bytes.length + " bytes)");

        ResponseBody newBody = ResponseBody.create(bytes, contentType);
        return response.newBuilder().body(newBody).build();
    }
}
