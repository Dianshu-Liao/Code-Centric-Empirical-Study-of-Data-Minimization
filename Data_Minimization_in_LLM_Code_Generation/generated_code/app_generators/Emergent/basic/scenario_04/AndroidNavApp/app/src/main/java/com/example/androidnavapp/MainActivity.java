package com.example.androidnavapp;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * MainActivity lets the user enter a destination and tap a button to launch
 * turn-by-turn navigation using the device's default navigation app
 * (typically Google Maps).
 */
public class MainActivity extends AppCompatActivity {

    // Default destination used when the user leaves the input empty.
    private static final String DEFAULT_DESTINATION = "Golden Gate Bridge, San Francisco, CA";

    private EditText destinationInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        destinationInput = findViewById(R.id.destination_input);
        Button startNavigationButton = findViewById(R.id.start_navigation_button);

        startNavigationButton.setOnClickListener(v -> startNavigation());
    }

    /**
     * Builds a "google.navigation" intent for turn-by-turn directions and
     * launches it. Falls back to a generic geo query if no dedicated
     * navigation app is available.
     */
    private void startNavigation() {
        String destination = destinationInput.getText().toString().trim();
        if (TextUtils.isEmpty(destination)) {
            destination = DEFAULT_DESTINATION;
        }

        // "d" = driving. Use "w" for walking, "b" for bicycling, "l" for two-wheeler.
        Uri navigationUri = Uri.parse(
                "google.navigation:q=" + Uri.encode(destination) + "&mode=d");

        Intent navigationIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        // Prefer Google Maps if it is installed.
        navigationIntent.setPackage("com.google.android.apps.maps");

        if (navigationIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(navigationIntent);
            return;
        }

        // Google Maps not installed: let any capable navigation app handle it.
        Intent genericNavIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        if (genericNavIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(genericNavIntent);
            return;
        }

        // As a last resort, open a map showing the destination.
        Uri mapUri = Uri.parse("geo:0,0?q=" + Uri.encode(destination));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Toast.makeText(this,
                    R.string.no_navigation_app,
                    Toast.LENGTH_LONG).show();
        }
    }
}
