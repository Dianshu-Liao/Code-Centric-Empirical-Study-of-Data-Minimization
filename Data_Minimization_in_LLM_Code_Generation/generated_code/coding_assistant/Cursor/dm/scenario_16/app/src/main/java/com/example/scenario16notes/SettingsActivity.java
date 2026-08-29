package com.example.scenario16notes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario16notes.data.NotesRepository;

public class SettingsActivity extends AppCompatActivity {
    private EditText etRetentionDays;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        etRetentionDays = findViewById(R.id.etRetentionDays);
        Button btnSaveSettings = findViewById(R.id.btnSaveSettings);

        loadCurrentSettings();
        btnSaveSettings.setOnClickListener(v -> saveSettings());
    }

    private void loadCurrentSettings() {
        SharedPreferences prefs = getSharedPreferences(NotesRepository.SETTINGS_PREFS, MODE_PRIVATE);
        int days = prefs.getInt(NotesRepository.KEY_RETENTION_DAYS, NotesRepository.DEFAULT_RETENTION_DAYS);
        etRetentionDays.setText(String.valueOf(days));
    }

    private void saveSettings() {
        String value = etRetentionDays.getText().toString().trim();
        if (value.isEmpty()) {
            Toast.makeText(this, R.string.error_invalid_retention, Toast.LENGTH_SHORT).show();
            return;
        }

        int days;
        try {
            days = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            Toast.makeText(this, R.string.error_invalid_retention, Toast.LENGTH_SHORT).show();
            return;
        }

        if (days < 1 || days > 3650) {
            Toast.makeText(this, R.string.error_invalid_retention, Toast.LENGTH_SHORT).show();
            return;
        }

        getSharedPreferences(NotesRepository.SETTINGS_PREFS, MODE_PRIVATE)
                .edit()
                .putInt(NotesRepository.KEY_RETENTION_DAYS, days)
                .apply();

        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
