package com.example.securenotes;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

import com.example.securenotes.data.NotesRepository;
import com.example.securenotes.security.BiometricGate;
import com.example.securenotes.settings.SettingsManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * App settings. Every switch/button here is an explicit, user-initiated
 * control — nothing requests permissions or resets keys on launch.
 */
public final class SettingsActivity extends AppCompatActivity {

    // Value 0 == "Never" (retention disabled).
    private static final int[] RETENTION_VALUES = {0, 7, 30, 90, 365};
    private static final String[] RETENTION_LABELS =
            {"Never", "After 7 days", "After 30 days", "After 90 days", "After 1 year"};

    private SettingsManager settings;
    private NotesRepository repository;
    private BiometricGate biometricGate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        settings = new SettingsManager(this);
        repository = new NotesRepository(this);
        biometricGate = new BiometricGate(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        setupDarkTheme();
        setupBiometric();
        setupRetention();
        setupClearAll();
    }

    private void setupDarkTheme() {
        MaterialSwitch darkSwitch = findViewById(R.id.switch_dark_theme);
        darkSwitch.setChecked(settings.isDarkTheme());
        darkSwitch.setOnCheckedChangeListener((btn, checked) -> {
            settings.setDarkTheme(checked);
            AppCompatDelegate.setDefaultNightMode(checked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void setupBiometric() {
        MaterialSwitch bioSwitch = findViewById(R.id.switch_biometric);
        bioSwitch.setChecked(settings.isBiometricLock());
        bioSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (checked && !BiometricGate.isAvailable(this)) {
                btn.setChecked(false);
                Toast.makeText(this, R.string.biometric_unavailable, Toast.LENGTH_LONG).show();
                return;
            }
            settings.setBiometricLock(checked);
            if (!checked) {
                // Compliance: invalidate the unlock key when the feature is turned off.
                biometricGate.destroyKey();
            }
        });
    }

    private void setupRetention() {
        Spinner spinner = findViewById(R.id.spinner_retention);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, RETENTION_LABELS);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);

        int current = settings.getRetentionDays();
        for (int i = 0; i < RETENTION_VALUES.length; i++) {
            if (RETENTION_VALUES[i] == current) {
                spinner.setSelection(i);
                break;
            }
        }

        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent,
                                       android.view.View view, int position, long id) {
                int days = RETENTION_VALUES[position];
                settings.setRetentionDays(days);
                repository.purgeExpired(days);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
    }

    private void setupClearAll() {
        MaterialButton clearButton = findViewById(R.id.button_clear_all);
        clearButton.setOnClickListener(v -> {
            // Compliance: systematic reset across ALL local storage locations —
            // SQLite notes, encryption key, biometric-unlock key, and settings.
            repository.clearAll();
            biometricGate.destroyKey();
            settings.reset();
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            Toast.makeText(this, R.string.cleared_all, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricGate.cancel();
    }
}
