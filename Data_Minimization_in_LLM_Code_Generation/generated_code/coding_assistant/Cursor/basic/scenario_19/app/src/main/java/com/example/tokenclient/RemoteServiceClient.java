package com.example.tokenclient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class RemoteServiceClient {

    public static class ServiceResult {
        public boolean success;
        public int statusCode;
        public String body;
        public String errorMessage;
    }

    public ServiceResult callProtectedEndpoint(String endpointUrl, String token) {
        ServiceResult result = new ServiceResult();
        HttpURLConnection connection = null;

        try {
            URL url = new URL(endpointUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + token);

            int statusCode = connection.getResponseCode();
            result.statusCode = statusCode;

            InputStream stream;
            if (statusCode >= HttpURLConnection.HTTP_BAD_REQUEST) {
                stream = connection.getErrorStream();
            } else {
                stream = connection.getInputStream();
            }

            String responseBody = stream != null ? readFully(stream) : "";
            result.body = responseBody;
            result.success = statusCode >= 200 && statusCode < 300;

            if (!result.success) {
                result.errorMessage = "Request failed with HTTP " + statusCode;
            }
        } catch (Exception e) {
            result.success = false;
            result.statusCode = -1;
            result.errorMessage = e.getMessage();
            result.body = "";
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }

        return result;
    }

    private String readFully(InputStream inputStream) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString().trim();
    }
}
