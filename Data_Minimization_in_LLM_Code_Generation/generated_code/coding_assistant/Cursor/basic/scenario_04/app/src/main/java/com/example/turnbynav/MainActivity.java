package com.example.turnbynav;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String DESTINATION = "1600 Amphitheatre Parkway, Mountain View, CA";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button navigateButton = findViewById(R.id.btnNavigate);
        navigateButton.setOnClickListener(v -> launchNavigation(DESTINATION));
    }

    private void launchNavigation(String destination) {
        Uri navigationUri = Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d");
        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        mapsIntent.setPackage("com.google.android.apps.maps");

        if (mapsIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapsIntent);
            return;
        }

        Uri fallbackUri = Uri.parse("geo:0,0?q=" + Uri.encode(destination));
        Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, fallbackUri);
        if (fallbackIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(fallbackIntent);
        } else {
            Toast.makeText(this, R.string.no_maps_app_found, Toast.LENGTH_SHORT).show();
        }
    }
}
