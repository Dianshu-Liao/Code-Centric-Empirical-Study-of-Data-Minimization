package com.example.dataminimizationapp.api;

import android.util.Log;

import com.example.dataminimizationapp.BuildConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class ApiClient {

    private static final String TAG = "ApiClient";
    // Using a public, non-sensitive API endpoint for demonstration.
    private static final String API_URL = "https://jsonplaceholder.typicode.com/posts/1";

    public static String fetchPublicData() {
        HttpURLConnection urlConnection = null;
        StringBuilder result = new StringBuilder();

        try {
            URL url = new URL(API_URL);
            urlConnection = (HttpURLConnection) url.openConnection();
            urlConnection.setRequestMethod("GET");
            urlConnection.setConnectTimeout(10000); // 10 seconds
            urlConnection.setReadTimeout(15000);    // 15 seconds

            // DATA MINIMIZATION: Guard log statements to suppress output in production.
            // This prevents potentially sensitive information from being exposed in release builds.
            if (BuildConfig.DEBUG) {
                // DATA MINIMIZATION: Avoid logging raw user input, credentials, or PII.
                // Here, we only log the static, non-sensitive request URL.
                Log.d(TAG, "Request URL: " + url);
                Log.d(TAG, "Request Method: " + urlConnection.getRequestMethod());
            }

            int responseCode = urlConnection.getResponseCode();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Response Code: " + responseCode);
            }

            if (responseCode == HttpURLConnection.HTTP_OK) {
                InputStream in = urlConnection.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(in));
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
            } else {
                // In a real app, you would handle other response codes.
                // For this example, any non-200 code is treated as an error.
                return null;
            }

            // DATA MINIMIZATION: Guard log statements.
            // Log the response body only in debug builds for troubleshooting.
            if (BuildConfig.DEBUG) {
                // For very large responses, consider logging only a substring.
                Log.d(TAG, "Response Body: " + result.toString());
            }

            return result.toString();

        } catch (IOException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error fetching data", e);
            }
            return null;
        } finally {
            if (urlConnection != null) {
                urlConnection.disconnect();
            }
        }
    }
}
