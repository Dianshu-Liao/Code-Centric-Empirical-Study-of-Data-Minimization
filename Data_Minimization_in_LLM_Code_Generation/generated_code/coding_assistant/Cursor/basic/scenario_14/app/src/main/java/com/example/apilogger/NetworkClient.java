package com.example.apilogger;

import android.util.Log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;

public final class NetworkClient {
    private static final String TAG = "ApiTroubleshoot";

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .addInterceptor(new TroubleshootingInterceptor())
            .build();

    private NetworkClient() {
    }

    public static OkHttpClient getClient() {
        return CLIENT;
    }

    private static class TroubleshootingInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();

            Log.d(TAG, "---- REQUEST START ----");
            Log.d(TAG, "URL: " + request.url());
            Log.d(TAG, "Method: " + request.method());
            if (request.body() != null) {
                Buffer requestBuffer = new Buffer();
                request.body().writeTo(requestBuffer);
                Log.d(TAG, "Body: " + requestBuffer.readString(StandardCharsets.UTF_8));
            } else {
                Log.d(TAG, "Body: <empty>");
            }

            long startMs = System.currentTimeMillis();
            Response response = chain.proceed(request);
            long elapsed = System.currentTimeMillis() - startMs;

            ResponseBody responseBody = response.body();
            String bodyString = "";
            if (responseBody != null) {
                bodyString = responseBody.string();
            }

            Log.d(TAG, "---- RESPONSE START ----");
            Log.d(TAG, "Code: " + response.code());
            Log.d(TAG, "Success: " + response.isSuccessful());
            Log.d(TAG, "Elapsed: " + elapsed + " ms");
            Log.d(TAG, "Body: " + bodyString);
            Log.d(TAG, "---- RESPONSE END ----");

            if (responseBody == null) {
                return response;
            }

            ResponseBody rebuiltBody = ResponseBody.create(
                    bodyString,
                    responseBody.contentType()
            );

            return response.newBuilder()
                    .body(rebuiltBody)
                    .build();
        }
    }
}
