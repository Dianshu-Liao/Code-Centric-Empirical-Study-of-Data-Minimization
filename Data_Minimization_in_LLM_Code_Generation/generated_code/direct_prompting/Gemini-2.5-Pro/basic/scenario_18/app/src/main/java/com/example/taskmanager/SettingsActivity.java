package com.example.taskmanager;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanager.data.AppPreferences;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsActivity extends AppCompatActivity {

    private SwitchMaterial switchNotifications;
    private AppPreferences appPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setTitle(R.string.settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        appPreferences = new AppPreferences(this);
        switchNotifications = findViewById(R.id.switch_notifications);

        switchNotifications.setChecked(appPreferences.areNotificationsEnabled());

        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            appPreferences.setNotificationsEnabled(isChecked);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
