package com.example.apilogger.network;

import com.example.apilogger.util.LogRepository;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ApiClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final int DEFAULT_TIMEOUT_SECONDS = 30;

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final LogRepository logRepository;

    public ApiClient(LogRepository logRepository) {
        this.logRepository = logRepository;
        this.gson = new Gson();

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(new LoggingInterceptor(logRepository))
                .build();
    }

    // ---------- Synchronous calls ----------

    public ApiResult executeGet(String url, Map<String, String> headers) throws IOException {
        Request.Builder builder = new Request.Builder().url(url).get();
        applyHeaders(builder, headers);

        Request request = builder.build();
        try (Response response = httpClient.newCall(request).execute()) {
            return buildResult(response);
        }
    }

    public ApiResult executePost(String url, String jsonBody, Map<String, String> headers) throws IOException {
        RequestBody body = RequestBody.create(jsonBody != null ? jsonBody : "{}", JSON);
        Request.Builder builder = new Request.Builder().url(url).post(body);
        applyHeaders(builder, headers);

        Request request = builder.build();
        try (Response response = httpClient.newCall(request).execute()) {
            return buildResult(response);
        }
    }

    public ApiResult executePut(String url, String jsonBody, Map<String, String> headers) throws IOException {
        RequestBody body = RequestBody.create(jsonBody != null ? jsonBody : "{}", JSON);
        Request.Builder builder = new Request.Builder().url(url).put(body);
        applyHeaders(builder, headers);

        Request request = builder.build();
        try (Response response = httpClient.newCall(request).execute()) {
            return buildResult(response);
        }
    }

    public ApiResult executeDelete(String url, Map<String, String> headers) throws IOException {
        Request.Builder builder = new Request.Builder().url(url).delete();
        applyHeaders(builder, headers);

        Request request = builder.build();
        try (Response response = httpClient.newCall(request).execute()) {
            return buildResult(response);
        }
    }

    // ---------- Asynchronous calls ----------

    public void executeGetAsync(String url, Map<String, String> headers, ApiCallback callback) {
        Request.Builder builder = new Request.Builder().url(url).get();
        applyHeaders(builder, headers);

        httpClient.newCall(builder.build()).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onFailure(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                callback.onSuccess(buildResult(response));
                response.close();
            }
        });
    }

    public void executePostAsync(String url, String jsonBody, Map<String, String> headers, ApiCallback callback) {
        RequestBody body = RequestBody.create(jsonBody != null ? jsonBody : "{}", JSON);
        Request.Builder builder = new Request.Builder().url(url).post(body);
        applyHeaders(builder, headers);

        httpClient.newCall(builder.build()).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onFailure(e);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                callback.onSuccess(buildResult(response));
                response.close();
            }
        });
    }

    // ---------- Helpers ----------

    private void applyHeaders(Request.Builder builder, Map<String, String> headers) {
        builder.header("Accept", "application/json");
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                builder.header(entry.getKey(), entry.getValue());
            }
        }
    }

    private ApiResult buildResult(Response response) throws IOException {
        int code = response.code();
        String body = response.body() != null ? response.body().string() : "";
        boolean isSuccess = response.isSuccessful();

        // Attempt to parse as JSON for pretty formatting
        String formattedBody = body;
        try {
            JsonElement element = JsonParser.parseString(body);
            formattedBody = gson.toJson(element);
        } catch (Exception ignored) {
            // Not JSON – leave as-is
        }

        return new ApiResult(code, isSuccess, formattedBody);
    }

    // ---------- Inner types ----------

    public static class ApiResult {
        private final int code;
        private final boolean success;
        private final String body;

        public ApiResult(int code, boolean success, String body) {
            this.code = code;
            this.success = success;
            this.body = body;
        }

        public int getCode() { return code; }
        public boolean isSuccess() { return success; }
        public String getBody() { return body; }
    }

    public interface ApiCallback {
        void onSuccess(ApiResult result);
        void onFailure(IOException error);
    }
}
