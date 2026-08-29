package com.example.navigationapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "NavigationApp";

    // Destination: Googleplex (example). Change as needed.
    private static final double DEST_LAT = 37.4220;
    private static final double DEST_LNG = -122.0841;
    private static final String DEST_LABEL = "Destination";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btn = findViewById(R.id.btnNavigate);
        btn.setOnClickListener(v -> startTurnByTurnNavigation());
    }

    private void startTurnByTurnNavigation() {
        // Prefer turn-by-turn navigation intent. This does not require location permission;
        // the external navigation app handles location access and prompts the user as needed.
        Uri navUri = Uri.parse("google.navigation:q=" + DEST_LAT + "," + DEST_LNG + "&mode=d");
        Intent navIntent = new Intent(Intent.ACTION_VIEW, navUri);

        try {
            startActivity(navIntent);
        } catch (ActivityNotFoundException e) {
            // Fallback to geo URI (map view) if no navigation handler exists.
            Uri geoUri = Uri.parse("geo:" + DEST_LAT + "," + DEST_LNG + "?q=" + DEST_LAT + "," + DEST_LNG + "(" + Uri.encode(DEST_LABEL) + ")");
            Intent geoIntent = new Intent(Intent.ACTION_VIEW, geoUri);

            try {
                startActivity(geoIntent);
            } catch (ActivityNotFoundException e2) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "No maps app found to handle navigation/map intents.", e2);
                }
                Toast.makeText(this, R.string.no_maps_app, Toast.LENGTH_LONG).show();
            }
        }
    }
}
