package com.example.apilogger.model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class ApiLogEntry {

    public enum LogType {
        REQUEST, RESPONSE, ERROR
    }

    public enum HttpMethod {
        GET, POST, PUT, DELETE, PATCH
    }

    private final String id;
    private final HttpMethod method;
    private final String url;
    private final String requestHeaders;
    private final String requestBody;
    private final int responseCode;
    private final String responseHeaders;
    private final String responseBody;
    private final long durationMs;
    private final String errorMessage;
    private final LogType logType;
    private final long timestamp;

    private ApiLogEntry(Builder builder) {
        this.id = UUID.randomUUID().toString();
        this.method = builder.method;
        this.url = builder.url;
        this.requestHeaders = builder.requestHeaders;
        this.requestBody = builder.requestBody;
        this.responseCode = builder.responseCode;
        this.responseHeaders = builder.responseHeaders;
        this.responseBody = builder.responseBody;
        this.durationMs = builder.durationMs;
        this.errorMessage = builder.errorMessage;
        this.logType = builder.logType;
        this.timestamp = System.currentTimeMillis();
    }

    // ---- Getters ----

    public String getId() {
        return id;
    }

    public HttpMethod getMethod() {
        return method;
    }

    public String getUrl() {
        return url;
    }

    public String getRequestHeaders() {
        return requestHeaders;
    }

    public String getRequestBody() {
        return requestBody;
    }

    public int getResponseCode() {
        return responseCode;
    }

    public String getResponseHeaders() {
        return responseHeaders;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public LogType getLogType() {
        return logType;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getFormattedTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    public String getSummary() {
        if (logType == LogType.ERROR) {
            return "ERROR | " + method + " " + url + " | " + errorMessage;
        }
        return method + " " + url + " → " + responseCode + " (" + durationMs + "ms)";
    }

    // ---- Builder ----

    public static class Builder {
        private HttpMethod method = HttpMethod.GET;
        private String url = "";
        private String requestHeaders = "";
        private String requestBody = "";
        private int responseCode = 0;
        private String responseHeaders = "";
        private String responseBody = "";
        private long durationMs = 0;
        private String errorMessage = "";
        private LogType logType = LogType.REQUEST;

        public Builder method(HttpMethod method) {
            this.method = method;
            return this;
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder requestHeaders(String requestHeaders) {
            this.requestHeaders = requestHeaders;
            return this;
        }

        public Builder requestBody(String requestBody) {
            this.requestBody = requestBody;
            return this;
        }

        public Builder responseCode(int responseCode) {
            this.responseCode = responseCode;
            return this;
        }

        public Builder responseHeaders(String responseHeaders) {
            this.responseHeaders = responseHeaders;
            return this;
        }

        public Builder responseBody(String responseBody) {
            this.responseBody = responseBody;
            return this;
        }

        public Builder durationMs(long durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder logType(LogType logType) {
            this.logType = logType;
            return this;
        }

        public ApiLogEntry build() {
            return new ApiLogEntry(this);
        }
    }
}
