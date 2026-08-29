package com.example.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.R;
import com.example.db.NotesDbHelper;
import com.example.model.AppSettings;
import com.example.security.SecurityUtils;
import com.example.storage.SettingsManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

public class SettingsActivity extends AppCompatActivity {

    private SettingsManager settingsManager;
    private NotesDbHelper dbHelper;

    private MaterialSwitch switchDarkMode;
    private MaterialSwitch switchHardwareEncryption;
    private TextInputEditText etRetentionDays;
    private Button btnClearAllData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        toolbar.setNavigationOnClickListener(v -> finish());

        settingsManager = new SettingsManager(this);
        dbHelper = new NotesDbHelper(this);

        switchDarkMode = findViewById(R.id.switchDarkMode);
        switchHardwareEncryption = findViewById(R.id.switchHardwareEncryption);
        etRetentionDays = findViewById(R.id.etRetentionDays);
        btnClearAllData = findViewById(R.id.btnClearAllData);

        AppSettings currentSettings = settingsManager.getSettings();

        switchDarkMode.setChecked(currentSettings.isDarkMode());
        switchHardwareEncryption.setChecked(currentSettings.isHardwareEncryption());
        etRetentionDays.setText(String.valueOf(currentSettings.getRetentionDays()));

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settingsManager.setDarkMode(isChecked);
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        switchHardwareEncryption.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settingsManager.setHardwareEncryption(isChecked);
            SecurityUtils.logDebug("Hardware encryption preference changed to: " + isChecked);
        });

        etRetentionDays.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    int days = Integer.parseInt(s.toString().trim());
                    settingsManager.setRetentionDays(days);
                } catch (NumberFormatException ignored) {}
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClearAllData.setOnClickListener(v -> {
            dbHelper.clearAllNotes();
            settingsManager.clearAllSettings();
            Toast.makeText(SettingsActivity.this, R.string.msg_data_cleared, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
