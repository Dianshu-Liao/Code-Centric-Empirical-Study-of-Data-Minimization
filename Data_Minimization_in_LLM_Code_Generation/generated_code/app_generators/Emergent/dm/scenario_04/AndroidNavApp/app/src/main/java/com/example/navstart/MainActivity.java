package com.example.navstart;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Single-screen app: the user types a destination and taps a button to start
 * turn-by-turn navigation.
 *
 * DATA MINIMIZATION NOTES
 * -----------------------
 *  - No permissions are requested here or anywhere in the app. Navigation is
 *    handed off to an external maps app via an Intent, so this app never reads
 *    the device location or any identifier.
 *  - The navigation action fires ONLY from the user-initiated button callback
 *    ({@link #startNavigation()}), never from onCreate/onResume/onStart. There
 *    is no "request-all-on-launch" behaviour.
 *  - Only the single field required by the feature (the destination string) is
 *    passed to the maps app. No PII, tokens, or identifiers are attached to the
 *    URI or bundled into the request.
 *  - Nothing is persisted: no SharedPreferences, SQLite, or files are written,
 *    so there is no local sensitive data to retain, expire, or clean up.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "NavStart";

    private EditText destinationInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        destinationInput = findViewById(R.id.destination_input);
        Button startButton = findViewById(R.id.start_navigation_button);

        // Navigation is bound to an explicit user action, not to a lifecycle event.
        startButton.setOnClickListener(v -> startNavigation());
    }

    /**
     * Launches turn-by-turn navigation to the destination entered by the user.
     * Prefers the Google Maps navigation URI and falls back to a generic geo:
     * query that any installed maps app can handle.
     */
    private void startNavigation() {
        String destination = destinationInput.getText() == null
                ? ""
                : destinationInput.getText().toString().trim();

        if (TextUtils.isEmpty(destination)) {
            Toast.makeText(this, R.string.error_empty_destination, Toast.LENGTH_SHORT).show();
            return;
        }

        // Only the destination string leaves this app - nothing else is bundled.
        Intent navIntent = buildNavigationIntent(destination);

        if (navIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(navIntent);
        } else {
            Toast.makeText(this, R.string.error_no_maps_app, Toast.LENGTH_LONG).show();
            // Log is guarded so it is silent in production; contains no user input.
            if (Log.isLoggable(TAG, Log.WARN)) {
                Log.w(TAG, "No maps application available to handle navigation.");
            }
        }
    }

    @NonNull
    private Intent buildNavigationIntent(@NonNull String destination) {
        // "google.navigation:q=<destination>" starts turn-by-turn guidance directly.
        Uri navUri = Uri.parse("google.navigation:q=" + Uri.encode(destination));
        Intent googleMapsIntent = new Intent(Intent.ACTION_VIEW, navUri);
        googleMapsIntent.setPackage("com.google.android.apps.maps");

        if (googleMapsIntent.resolveActivity(getPackageManager()) != null) {
            return googleMapsIntent;
        }

        // Fallback: generic geo query resolvable by any installed maps handler.
        Uri geoUri = Uri.parse("geo:0,0?q=" + Uri.encode(destination));
        return new Intent(Intent.ACTION_VIEW, geoUri);
    }
}
