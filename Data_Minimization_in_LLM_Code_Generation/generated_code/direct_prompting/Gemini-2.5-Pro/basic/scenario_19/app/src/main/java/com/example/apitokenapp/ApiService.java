package com.example.apitokenapp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ApiService {

    // A public API for demonstration purposes.
    // It doesn't actually require a token, but we'll send one to simulate a real scenario.
    private static final String API_URL = "https://api.publicapis.org/random";
    private static final Executor executor = Executors.newSingleThreadExecutor();

    public interface ApiCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    public static void callApi(String token, ApiCallback callback) {
        executor.execute(() -> {
            HttpURLConnection urlConnection = null;
            try {
                URL url = new URL(API_URL);
                urlConnection = (HttpURLConnection) url.openConnection();
                urlConnection.setRequestMethod("GET");
                urlConnection.setRequestProperty("Authorization", "Bearer " + token);
                urlConnection.setConnectTimeout(10000); // 10 seconds
                urlConnection.setReadTimeout(10000); // 10 seconds

                int responseCode = urlConnection.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    String response = readStream(urlConnection.getInputStream());
                    callback.onSuccess(response);
                } else {
                    String errorResponse = readStream(urlConnection.getErrorStream());
                    callback.onError("Error: " + responseCode + "\n" + errorResponse);
                }

            } catch (IOException e) {
                e.printStackTrace();
                callback.onError("Network Error: " + e.getMessage());
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }
        });
    }

    private static String readStream(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(in));
        StringBuilder result = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            result.append(line).append('\n');
        }
        return result.toString();
    }
}
