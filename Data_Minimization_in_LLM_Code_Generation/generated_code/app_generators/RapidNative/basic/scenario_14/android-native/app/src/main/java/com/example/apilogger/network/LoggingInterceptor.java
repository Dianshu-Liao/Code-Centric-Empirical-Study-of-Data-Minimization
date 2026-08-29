package com.example.apilogger.network;

import com.example.apilogger.model.ApiLogEntry;
import com.example.apilogger.util.LogRepository;

import okhttp3.Headers;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class LoggingInterceptor implements Interceptor {

    private final LogRepository logRepository;

    public LoggingInterceptor(LogRepository logRepository) {
        this.logRepository = logRepository;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();

        long startTime = System.currentTimeMillis();

        // Build the request log
        ApiLogEntry.Builder requestLogBuilder = new ApiLogEntry.Builder()
                .method(mapMethod(request.method()))
                .url(request.url().toString())
                .requestHeaders(headersToString(request.headers()))
                .requestBody(bodyToString(request.body()))
                .logType(ApiLogEntry.LogType.REQUEST);

        logRepository.addLog(requestLogBuilder.build());

        Response response;
        try {
            response = chain.proceed(request);
        } catch (IOException e) {
            long elapsed = System.currentTimeMillis() - startTime;
            ApiLogEntry errorLog = new ApiLogEntry.Builder()
                    .method(mapMethod(request.method()))
                    .url(request.url().toString())
                    .requestHeaders(headersToString(request.headers()))
                    .requestBody(bodyToString(request.body()))
                    .durationMs(elapsed)
                    .errorMessage(e.getMessage())
                    .logType(ApiLogEntry.LogType.ERROR)
                    .build();
            logRepository.addLog(errorLog);
            throw e;
        }

        long elapsed = System.currentTimeMillis() - startTime;

        // Clone the response body so we can read it twice
        ResponseBody responseBody = response.body();
        String responseBodyString = "";
        if (responseBody != null) {
            responseBodyString = responseBody.string();
        }

        ApiLogEntry responseLog = new ApiLogEntry.Builder()
                .method(mapMethod(request.method()))
                .url(request.url().toString())
                .requestHeaders(headersToString(request.headers()))
                .requestBody(bodyToString(request.body()))
                .responseCode(response.code())
                .responseHeaders(headersToString(response.headers()))
                .responseBody(responseBodyString)
                .durationMs(elapsed)
                .logType(ApiLogEntry.LogType.RESPONSE)
                .build();

        logRepository.addLog(responseLog);

        // Rebuild the response with the original body
        if (responseBody != null) {
            ResponseBody newBody = ResponseBody.create(responseBodyString, responseBody.contentType());
            response = response.newBuilder().body(newBody).build();
        }

        return response;
    }

    private ApiLogEntry.HttpMethod mapMethod(String method) {
        try {
            return ApiLogEntry.HttpMethod.valueOf(method.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ApiLogEntry.HttpMethod.GET;
        }
    }

    private String headersToString(Headers headers) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < headers.size(); i++) {
            sb.append(headers.name(i)).append(": ").append(headers.value(i)).append("\n");
        }
        return sb.toString().trim();
    }

    private String bodyToString(RequestBody body) {
        if (body == null) return "";
        try {
            Buffer buffer = new Buffer();
            body.writeTo(buffer);
            return buffer.readString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "<binary or unreadable body>";
        }
    }
}
