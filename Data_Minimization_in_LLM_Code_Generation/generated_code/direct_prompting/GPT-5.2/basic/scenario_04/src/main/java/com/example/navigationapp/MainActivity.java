package com.example.navigationapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Destination: Googleplex (example). Change as needed.
    private static final double DEST_LAT = 37.4220;
    private static final double DEST_LNG = -122.0841;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnNavigate = findViewById(R.id.btnNavigate);
        btnNavigate.setOnClickListener(v -> startTurnByTurnNavigation(DEST_LAT, DEST_LNG));
    }

    private void startTurnByTurnNavigation(double lat, double lng) {
        // Google Maps navigation intent (turn-by-turn)
        Uri gmmIntentUri = Uri.parse("google.navigation:q=" + lat + "," + lng + "&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            // Fallback: open in any maps app / browser that can handle geo intent
            Uri fallbackUri = Uri.parse("geo:0,0?q=" + lat + "," + lng);
            Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, fallbackUri);
            try {
                startActivity(fallbackIntent);
            } catch (ActivityNotFoundException ex) {
                Toast.makeText(this, "No maps app found to handle navigation.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
