package com.example.bugreporter.network;

import android.util.Log;

import com.example.bugreporter.model.BugReport;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ApiService {

    private static final String TAG = "ApiService";
    // Replace with your actual backend API endpoint
    private static final String API_URL = "https://api.example.com/bugs";

    public static boolean submitBugReport(BugReport report) {
        HttpURLConnection urlConnection = null;
        try {
            // 1. Create JSON object from the report
            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("feedback", report.getFeedback());
            jsonPayload.put("deviceModel", report.getDeviceModel());
            jsonPayload.put("deviceManufacturer", report.getDeviceManufacturer());
            jsonPayload.put("androidVersion", report.getAndroidVersion());

            // 2. Create connection
            URL url = new URL(API_URL);
            urlConnection = (HttpURLConnection) url.openConnection();
            urlConnection.setRequestMethod("POST");
            urlConnection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            urlConnection.setRequestProperty("Accept", "application/json");
            urlConnection.setDoOutput(true);
            urlConnection.setConnectTimeout(10000); // 10 seconds
            urlConnection.setReadTimeout(10000); // 10 seconds

            // 3. Write JSON data to the request body
            try (OutputStream os = urlConnection.getOutputStream();
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                writer.write(jsonPayload.toString());
                writer.flush();
            }

            // 4. Get response code
            int responseCode = urlConnection.getResponseCode();
            Log.d(TAG, "POST Response Code :: " + responseCode);

            // We consider 2xx response codes as success
            return responseCode >= 200 && responseCode < 300;

        } catch (JSONException | IOException e) {
            Log.e(TAG, "Error submitting bug report", e);
            return false;
        } finally {
            if (urlConnection != null) {
                urlConnection.disconnect();
            }
        }
    }
}
