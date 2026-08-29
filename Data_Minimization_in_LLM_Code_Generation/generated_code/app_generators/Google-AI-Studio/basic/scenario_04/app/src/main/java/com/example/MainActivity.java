package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Main Activity providing UI to start turn-by-turn navigation.
 */
public class MainActivity extends AppCompatActivity {

    private EditText etDestination;
    private RadioGroup rgTransportMode;
    private RadioButton rbDriving;
    private RadioButton rbWalking;
    private RadioButton rbBicycling;
    private Button btnStartNavigation;
    private Button btnQuickGoogleplex;
    private Button btnQuickAirport;
    private Button btnQuickTimesSquare;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etDestination = findViewById(R.id.etDestination);
        rgTransportMode = findViewById(R.id.rgTransportMode);
        rbDriving = findViewById(R.id.rbDriving);
        rbWalking = findViewById(R.id.rbWalking);
        rbBicycling = findViewById(R.id.rbBicycling);
        btnStartNavigation = findViewById(R.id.btnStartNavigation);
        btnQuickGoogleplex = findViewById(R.id.btnQuickGoogleplex);
        btnQuickAirport = findViewById(R.id.btnQuickAirport);
        btnQuickTimesSquare = findViewById(R.id.btnQuickTimesSquare);
    }

    private void setupListeners() {
        btnStartNavigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleStartNavigation();
            }
        });

        btnQuickGoogleplex.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("1600 Amphitheatre Pkwy, Mountain View, CA");
                handleStartNavigation();
            }
        });

        btnQuickAirport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("San Francisco International Airport (SFO)");
                handleStartNavigation();
            }
        });

        btnQuickTimesSquare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etDestination.setText("Times Square, Manhattan, NY");
                handleStartNavigation();
            }
        });
    }

    private void handleStartNavigation() {
        String destination = etDestination.getText() != null ? etDestination.getText().toString().trim() : "";

        if (TextUtils.isEmpty(destination)) {
            etDestination.setError(getString(R.string.error_empty_destination));
            Toast.makeText(this, R.string.error_empty_destination, Toast.LENGTH_SHORT).show();
            return;
        }

        NavigationHelper.TransportMode selectedMode = NavigationHelper.TransportMode.DRIVING;
        int checkedId = rgTransportMode.getCheckedRadioButtonId();

        if (checkedId == R.id.rbWalking) {
            selectedMode = NavigationHelper.TransportMode.WALKING;
        } else if (checkedId == R.id.rbBicycling) {
            selectedMode = NavigationHelper.TransportMode.BICYCLING;
        }

        boolean launched = NavigationHelper.startTurnByTurnNavigation(this, destination, selectedMode);
        if (launched) {
            Toast.makeText(this, "Launching turn-by-turn navigation...", Toast.LENGTH_SHORT).show();
        }
    }
}
