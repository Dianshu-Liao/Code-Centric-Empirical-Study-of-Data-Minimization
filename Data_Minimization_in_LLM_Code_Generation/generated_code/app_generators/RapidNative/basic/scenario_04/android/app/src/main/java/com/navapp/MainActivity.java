package com.navapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class MainActivity extends AppCompatActivity {

    private TextInputLayout latitudeInputLayout;
    private TextInputLayout longitudeInputLayout;
    private TextInputEditText latitudeInput;
    private TextInputEditText longitudeInput;
    private MaterialButton startNavigationButton;
    private Chip chipGoldenGate;
    private Chip chipTimesSquare;
    private Chip chipEiffel;
    private Chip chipColosseum;

    // Preset destinations (name, lat, lng)
    private static final double[][] PRESETS = {
        {37.8199, -122.4783},   // Golden Gate Bridge
        {40.7580, -73.9855},    // Times Square
        {48.8584, 2.2945},      // Eiffel Tower
        {41.8902, 12.4922}      // Colosseum
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        setupListeners();
    }

    private void bindViews() {
        latitudeInputLayout = findViewById(R.id.latitudeInputLayout);
        longitudeInputLayout = findViewById(R.id.longitudeInputLayout);
        latitudeInput = findViewById(R.id.latitudeInput);
        longitudeInput = findViewById(R.id.longitudeInput);
        startNavigationButton = findViewById(R.id.startNavigationButton);
        chipGoldenGate = findViewById(R.id.chipGoldenGate);
        chipTimesSquare = findViewById(R.id.chipTimesSquare);
        chipEiffel = findViewById(R.id.chipEiffel);
        chipColosseum = findViewById(R.id.chipColosseum);
    }

    private void setupListeners() {
        // Start navigation button
        startNavigationButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onStartNavigationClicked();
            }
        });

        // Keyboard "Done" on longitude field triggers navigation
        longitudeInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                onStartNavigationClicked();
                return true;
            }
            return false;
        });

        // Clear error on text change
        TextWatcher errorClearingWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                latitudeInputLayout.setError(null);
                longitudeInputLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        latitudeInput.addTextChangedListener(errorClearingWatcher);
        longitudeInput.addTextChangedListener(errorClearingWatcher);

        // Preset chip listeners
        chipGoldenGate.setOnClickListener(v -> selectPreset(0));
        chipTimesSquare.setOnClickListener(v -> selectPreset(1));
        chipEiffel.setOnClickListener(v -> selectPreset(2));
        chipColosseum.setOnClickListener(v -> selectPreset(3));
    }

    private void selectPreset(int index) {
        double lat = PRESETS[index][0];
        double lng = PRESETS[index][1];
        latitudeInput.setText(String.valueOf(lat));
        longitudeInput.setText(String.valueOf(lng));

        // Clear chip selections — only keep the tapped one
        Chip[] chips = {chipGoldenGate, chipTimesSquare, chipEiffel, chipColosseum};
        for (int i = 0; i < chips.length; i++) {
            chips[i].setChecked(i == index);
        }
    }

    private void onStartNavigationClicked() {
        String latStr = latitudeInput.getText() != null
                ? latitudeInput.getText().toString().trim()
                : "";
        String lngStr = longitudeInput.getText() != null
                ? longitudeInput.getText().toString().trim()
                : "";

        if (!validateInputs(latStr, lngStr)) {
            return;
        }

        double latitude = Double.parseDouble(latStr);
        double longitude = Double.parseDouble(lngStr);

        launchNavigation(latitude, longitude);
    }

    private boolean validateInputs(String latStr, String lngStr) {
        boolean valid = true;

        if (latStr.isEmpty()) {
            latitudeInputLayout.setError("Latitude is required");
            valid = false;
        } else {
            try {
                double lat = Double.parseDouble(latStr);
                if (lat < -90.0 || lat > 90.0) {
                    latitudeInputLayout.setError("Must be between -90 and 90");
                    valid = false;
                }
            } catch (NumberFormatException e) {
                latitudeInputLayout.setError("Invalid number");
                valid = false;
            }
        }

        if (lngStr.isEmpty()) {
            longitudeInputLayout.setError("Longitude is required");
            valid = false;
        } else {
            try {
                double lng = Double.parseDouble(lngStr);
                if (lng < -180.0 || lng > 180.0) {
                    longitudeInputLayout.setError("Must be between -180 and 180");
                    valid = false;
                }
            } catch (NumberFormatException e) {
                longitudeInputLayout.setError("Invalid number");
                valid = false;
            }
        }

        return valid;
    }

    /**
     * Launches turn-by-turn navigation using Google Maps.
     * Falls back to a geo intent if Google Maps is not available.
     */
    private void launchNavigation(double latitude, double longitude) {
        // Build the Google Maps navigation URI.
        // "google.navigation:" scheme triggers turn-by-turn with driving directions.
        Uri navUri = Uri.parse("google.navigation:q=" + latitude + "," + longitude + "&mode=d");

        Intent navIntent = new Intent(Intent.ACTION_VIEW, navUri);
        navIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(navIntent);
        } catch (ActivityNotFoundException e) {
            // Google Maps not installed — fall back to a generic geo intent.
            launchGeoFallback(latitude, longitude);
        }
    }

    /**
     * Fallback: launches a generic geo: URI so the system can pick any
     * available maps/navigation app installed on the device.
     */
    private void launchGeoFallback(double latitude, double longitude) {
        Uri geoUri = Uri.parse("geo:" + latitude + "," + longitude
                + "?q=" + latitude + "," + longitude
                + "&mode=d");

        Intent geoIntent = new Intent(Intent.ACTION_VIEW, geoUri);

        try {
            startActivity(geoIntent);
        } catch (ActivityNotFoundException ex) {
            Toast.makeText(this,
                    R.string.maps_not_found,
                    Toast.LENGTH_LONG).show();
        }
    }
}
