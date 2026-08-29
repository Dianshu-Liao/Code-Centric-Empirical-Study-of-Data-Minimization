package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Main Activity providing a turn-by-turn navigation launcher UI in Java.
 *
 * Compliance & Data Minimization:
 * - Direct user-initiated triggers only.
 * - Zero background tracking or persistent identifier storage.
 * - Logs protected via BuildConfig.DEBUG.
 */
public class MainActivity extends Activity {

    private static final String TAG = "MainActivity";

    private EditText etDestination;
    private RadioGroup rgTravelMode;
    private RadioButton rbDriving;
    private RadioButton rbWalking;
    private RadioButton rbBicycling;
    private Button btnStartNavigation;
    private Button btnQuickAirport;
    private Button btnQuickTimesSquare;
    private Button btnQuickEiffel;
    private TextView tvRouteSummary;
    private TextView tvStepInstructions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etDestination = findViewById(R.id.etDestination);
        rgTravelMode = findViewById(R.id.rgTravelMode);
        rbDriving = findViewById(R.id.rbDriving);
        rbWalking = findViewById(R.id.rbWalking);
        rbBicycling = findViewById(R.id.rbBicycling);
        btnStartNavigation = findViewById(R.id.btnStartNavigation);
        btnQuickAirport = findViewById(R.id.btnQuickAirport);
        btnQuickTimesSquare = findViewById(R.id.btnQuickTimesSquare);
        btnQuickEiffel = findViewById(R.id.btnQuickEiffel);
        tvRouteSummary = findViewById(R.id.tvRouteSummary);
        tvStepInstructions = findViewById(R.id.tvStepInstructions);
    }

    private void setupListeners() {
        btnStartNavigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleStartNavigation();
            }
        });

        btnQuickAirport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("San Francisco International Airport (SFO)");
                updateRoutePreview("San Francisco International Airport (SFO)");
            }
        });

        btnQuickTimesSquare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("Times Square, New York, NY");
                updateRoutePreview("Times Square, New York, NY");
            }
        });

        btnQuickEiffel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("Eiffel Tower, Paris, France");
                updateRoutePreview("Eiffel Tower, Paris, France");
            }
        });

        rgTravelMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                String currentDest = etDestination.getText().toString().trim();
                if (!TextUtils.isEmpty(currentDest)) {
                    updateRoutePreview(currentDest);
                }
            }
        });
    }

    private void handleStartNavigation() {
        String addressInput = etDestination.getText().toString().trim();

        if (TextUtils.isEmpty(addressInput)) {
            Toast.makeText(this, "Please enter a destination address or name.", Toast.LENGTH_SHORT).show();
            return;
        }

        NavigationLauncher.TravelMode mode = getSelectedTravelMode();
        Destination destination = new Destination("User Destination", addressInput);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "User launched navigation to: " + destination.getAddress() + " in mode: " + mode);
        }

        updateRoutePreview(addressInput);

        // Launch turn-by-turn navigation via explicit native Intent
        NavigationLauncher.startTurnByTurnNavigation(this, destination, mode);
    }

    private NavigationLauncher.TravelMode getSelectedTravelMode() {
        int checkedId = rgTravelMode.getCheckedRadioButtonId();
        if (checkedId == R.id.rbWalking) {
            return NavigationLauncher.TravelMode.WALKING;
        } else if (checkedId == R.id.rbBicycling) {
            return NavigationLauncher.TravelMode.BICYCLING;
        } else {
            return NavigationLauncher.TravelMode.DRIVING;
        }
    }

    private void updateRoutePreview(String destinationAddress) {
        NavigationLauncher.TravelMode mode = getSelectedTravelMode();
        String modeName = "Driving";
        if (mode == NavigationLauncher.TravelMode.WALKING) {
            modeName = "Walking";
        } else if (mode == NavigationLauncher.TravelMode.BICYCLING) {
            modeName = "Bicycling";
        }

        tvRouteSummary.setText("Target: " + destinationAddress + " (" + modeName + ")");
        tvStepInstructions.setText("1. Turn-by-turn route prepared for " + modeName + ".\n2. Tap 'START TURN-BY-TURN NAVIGATION' to open live voice-guided GPS.");
    }
}
