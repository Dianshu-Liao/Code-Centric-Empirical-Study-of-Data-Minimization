package com.example.simplenavigationapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Find the button from the layout
        Button navigateButton = findViewById(R.id.navigate_button);

        // Set a click listener on the button
        navigateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startNavigation();
            }
        });
    }

    /**
     * Creates and starts an Intent to launch a navigation app.
     */
    private void startNavigation() {
        // Define the destination coordinates (e.g., Eiffel Tower, Paris)
        double destinationLatitude = 48.8584;
        double destinationLongitude = 2.2945;

        // Create a Uri from an intent string. Use the "google.navigation:q=" format
        // for turn-by-turn navigation.
        Uri gmmIntentUri = Uri.parse("google.navigation:q=" + destinationLatitude + "," + destinationLongitude);

        // Create an Intent from gmmIntentUri. Set the action to ACTION_VIEW
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);

        // Make the Intent explicit by setting the Google Maps package
        // This will guarantee that the user is sent to Google Maps,
        // instead of being prompted to select an app.
        mapIntent.setPackage("com.google.android.apps.maps");

        try {
            // Attempt to start an activity that can handle the Intent
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            // This exception is thrown if Google Maps is not installed
            Toast.makeText(this, "Google Maps is not installed. Please install it to use navigation.", Toast.LENGTH_LONG).show();
        }
    }
}
