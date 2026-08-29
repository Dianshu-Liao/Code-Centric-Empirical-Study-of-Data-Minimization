package com.example.navigationlauncher;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final String DESTINATION = "1600 Amphitheatre Parkway, Mountain View, CA";
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.textStatus);
        Button navigateButton = findViewById(R.id.buttonNavigate);

        statusText.setText(getString(R.string.destination_label, DESTINATION));
        navigateButton.setOnClickListener(v -> startTurnByTurnNavigation(DESTINATION));
    }

    private void startTurnByTurnNavigation(String destination) {
        Intent googleNavIntent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d")
        );
        googleNavIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(googleNavIntent);
        } catch (ActivityNotFoundException notFoundException) {
            String encodedDestination = encodeForUrl(destination);
            Uri webUri = Uri.parse(
                    "https://www.google.com/maps/dir/?api=1&destination="
                            + encodedDestination
                            + "&travelmode=driving"
            );
            Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, webUri);
            startActivity(fallbackIntent);
        }
    }

    private String encodeForUrl(String input) {
        try {
            return URLEncoder.encode(input, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException impossible) {
            return Uri.encode(input);
        }
    }
}
