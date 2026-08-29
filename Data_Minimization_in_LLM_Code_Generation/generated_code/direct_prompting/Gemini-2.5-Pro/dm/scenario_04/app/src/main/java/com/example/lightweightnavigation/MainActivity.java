package com.example.lightweightnavigation;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // A hardcoded destination to avoid requesting user input or storing location data.
    // Destination: Eiffel Tower, Paris, France
    private static final String DESTINATION_LAT = "48.858370";
    private static final String DESTINATION_LNG = "2.294481";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button navigateButton = findViewById(R.id.navigateButton);

        // The permission request is tied to a user-initiated feature (button click).
        // In this case, no permission is requested by this app; the action is delegated.
        navigateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startTurnByTurnNavigation();
            }
        });
    }

    private void startTurnByTurnNavigation() {
        // Logging is guarded to prevent sensitive output in production builds.
        // This log does not contain PII, credentials, or raw user input.
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Navigation button clicked. Attempting to launch navigation.");
        }

        // Create a Uri for turn-by-turn navigation using the "google.navigation" scheme.
        // This is a specific intent for Google Maps to start navigation immediately.
        Uri gmmIntentUri = Uri.parse("google.navigation:q=" + DESTINATION_LAT + "," + DESTINATION_LNG);

        // Create an Intent to view the Uri. This will be handled by an external maps application.
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        // Explicitly set the package to Google Maps. This avoids an app chooser dialog.
        mapIntent.setPackage("com.google.android.apps.maps");

        // Verify that the intent will resolve to an activity. This is a crucial check
        // to prevent the app from crashing if Google Maps is not installed.
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            // Provide clear feedback to the user if the required application is missing.
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Google Maps is not installed. Cannot start navigation.");
            }
            Toast.makeText(this, R.string.maps_not_installed_message, Toast.LENGTH_LONG).show();
        }
    }
}
