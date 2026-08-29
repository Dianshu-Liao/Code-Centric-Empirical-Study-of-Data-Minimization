package com.diary.app;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.diary.app.data.DiaryDatabaseHelper;
import com.diary.app.util.BiometricAuthHelper;
import com.diary.app.util.DataRetentionManager;

/**
 * Settings screen for:
 * - Toggling biometric app-lock (user-initiated; not requested on launch).
 * - Configuring data retention period.
 * - Wiping all locally stored data.
 *
 * Compliance: biometric toggle is explicitly user-initiated — the permission
 * is never requested automatically or in a lifecycle callback.
 */
public class SettingsActivity extends AppCompatActivity {

    private BiometricAuthHelper biometricAuthHelper;
    private DataRetentionManager retentionManager;
    private DiaryDatabaseHelper dbHelper;

    private Switch biometricSwitch;
    private Spinner retentionSpinner;
    private View wipeDataButton;

    private static final int[] RETENTION_OPTIONS_DAYS = {
            DataRetentionManager.MIN_RETENTION_DAYS,  // 30
            90,
            180,
            DataRetentionManager.DEFAULT_RETENTION_DAYS,  // 365
            730,
            DataRetentionManager.RETENTION_INDEFINITE
    };

    private static final String[] RETENTION_OPTIONS_LABELS = {
            "30 days",
            "90 days",
            "180 days",
            "1 year",
            "2 years",
            "Indefinite"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        biometricAuthHelper = new BiometricAuthHelper(this);
        dbHelper = new DiaryDatabaseHelper(this);
        retentionManager = new DataRetentionManager(this, dbHelper);

        biometricSwitch = findViewById(R.id.switch_biometric);
        retentionSpinner = findViewById(R.id.spinner_retention);
        wipeDataButton = findViewById(R.id.btn_wipe_data);
        View backButton = findViewById(R.id.btn_back);
        TextView biometricStatusText = findViewById(R.id.text_biometric_status);

        // Biometric toggle — only available if device supports it
        if (biometricAuthHelper.isBiometricAvailable()) {
            biometricSwitch.setChecked(biometricAuthHelper.isBiometricEnabled());
            biometricStatusText.setText("Available");
            biometricSwitch.setEnabled(true);
        } else {
            biometricSwitch.setChecked(false);
            biometricSwitch.setEnabled(false);
            biometricStatusText.setText("Not available on this device");
        }

        biometricSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                // User-initiated: show biometric prompt to confirm enabling
                biometricAuthHelper.authenticate(this,
                        () -> {
                            biometricAuthHelper.setBiometricEnabled(true);
                            runOnUiThread(() ->
                                    Toast.makeText(this, "Biometric lock enabled", Toast.LENGTH_SHORT).show());
                        },
                        () -> {
                            biometricAuthHelper.setBiometricEnabled(false);
                            runOnUiThread(() -> biometricSwitch.setChecked(false));
                        },
                        () -> {
                            biometricAuthHelper.setBiometricEnabled(false);
                            runOnUiThread(() -> biometricSwitch.setChecked(false));
                        });
            } else {
                biometricAuthHelper.setBiometricEnabled(false);
                Toast.makeText(this, "Biometric lock disabled", Toast.LENGTH_SHORT).show();
            }
        });

        // Retention spinner
        ArrayAdapter<String> retentionAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, RETENTION_OPTIONS_LABELS);
        retentionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        retentionSpinner.setAdapter(retentionAdapter);

        int currentRetention = retentionManager.getRetentionDays();
        for (int i = 0; i < RETENTION_OPTIONS_DAYS.length; i++) {
            if (RETENTION_OPTIONS_DAYS[i] == currentRetention) {
                retentionSpinner.setSelection(i);
                break;
            }
        }

        retentionSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int selectedDays = RETENTION_OPTIONS_DAYS[position];
                retentionManager.setRetentionDays(selectedDays);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Wipe data — requires explicit confirmation
        wipeDataButton.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Wipe All Data")
                    .setMessage("This will permanently delete all diary entries and reset settings. "
                            + "This action cannot be undone.")
                    .setPositiveButton("Wipe Data", (dialog, which) -> {
                        retentionManager.wipeAllData();
                        biometricAuthHelper.setBiometricEnabled(false);
                        biometricSwitch.setChecked(false);
                        dialog.dismiss();
                        Toast.makeText(this, "All data wiped", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    .show();
        });

        backButton.setOnClickListener(v -> finish());
    }
}
