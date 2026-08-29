package com.example.scenario13;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class AuthApiClient {
    private static final String LOGIN_URL = "https://example.com/api/v1/login";

    public AuthResponse login(String email, String password) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(LOGIN_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");

            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);

            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload);
            }

            int status = connection.getResponseCode();
            InputStream input = status >= 200 && status < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            String responseBody = readFully(input);
            if (status >= 200 && status < 300) {
                JSONObject responseJson = new JSONObject(responseBody);
                String token = responseJson.optString("token", "");
                long expiresInSec = responseJson.optLong("expiresInSec", 900);
                if (token.isEmpty()) {
                    return AuthResponse.failure("TOKEN_MISSING", status, null);
                }
                return AuthResponse.success(token, expiresInSec, status);
            }

            if (status == 401 || status == 403) {
                return AuthResponse.failure("INVALID_CREDENTIALS", status, null);
            }
            return AuthResponse.failure("SERVER_REJECTED", status, null);
        } catch (Exception e) {
            return AuthResponse.failure("NETWORK_ERROR", -1, e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readFully(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    public static final class AuthResponse {
        private final boolean success;
        private final String token;
        private final long expiresInSec;
        private final String failureCode;
        private final int httpStatus;
        private final Throwable error;

        private AuthResponse(boolean success, String token, long expiresInSec, String failureCode, int httpStatus, Throwable error) {
            this.success = success;
            this.token = token;
            this.expiresInSec = expiresInSec;
            this.failureCode = failureCode;
            this.httpStatus = httpStatus;
            this.error = error;
        }

        static AuthResponse success(String token, long expiresInSec, int httpStatus) {
            return new AuthResponse(true, token, expiresInSec, null, httpStatus, null);
        }

        static AuthResponse failure(String failureCode, int httpStatus, Throwable error) {
            return new AuthResponse(false, null, 0L, failureCode, httpStatus, error);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getToken() {
            return token;
        }

        public long getExpiresInSec() {
            return expiresInSec;
        }

        public String getFailureCode() {
            return failureCode;
        }

        public int getHttpStatus() {
            return httpStatus;
        }

        public Throwable getError() {
            return error;
        }
    }
}
