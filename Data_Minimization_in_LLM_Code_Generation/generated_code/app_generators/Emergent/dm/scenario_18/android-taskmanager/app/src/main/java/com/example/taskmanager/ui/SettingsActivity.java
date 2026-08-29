package com.example.taskmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

import com.example.taskmanager.R;
import com.example.taskmanager.prefs.AppPreferences;
import com.example.taskmanager.util.RetentionPolicy;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

/**
 * Settings + the systematic cleanup controls (lock, purge, full reset). These
 * are the explicit user-initiated triggers for the retention/cleanup policy.
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        MaterialSwitch darkSwitch = findViewById(R.id.switch_dark);
        darkSwitch.setChecked(AppPreferences.isDarkTheme(this));
        darkSwitch.setOnCheckedChangeListener((b, checked) -> {
            AppPreferences.setDarkTheme(this, checked);
            AppCompatDelegate.setDefaultNightMode(checked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });

        final android.widget.TextView retentionLabel = findViewById(R.id.label_retention);
        Slider retentionSlider = findViewById(R.id.slider_retention);
        int days = AppPreferences.getRetentionDays(this);
        retentionSlider.setValue(days);
        retentionLabel.setText(getString(R.string.retention_days_fmt, days));
        retentionSlider.addOnChangeListener((slider, value, fromUser) -> {
            int d = (int) value;
            AppPreferences.setRetentionDays(this, d);
            retentionLabel.setText(getString(R.string.retention_days_fmt, d));
        });

        findViewById(R.id.button_purge).setOnClickListener(this::onPurgeNow);
        findViewById(R.id.button_lock).setOnClickListener(this::onLockNow);
        findViewById(R.id.button_reset).setOnClickListener(this::onResetAll);
    }

    private void onPurgeNow(View v) {
        RetentionPolicy.enforce(this);
        Toast.makeText(this, R.string.purge_done, Toast.LENGTH_SHORT).show();
    }

    private void onLockNow(View v) {
        // Cleanup on logout: clear the in-memory session and return to lock.
        RetentionPolicy.lockSession();
        Intent i = new Intent(this, UnlockActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void onResetAll(View v) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(R.string.reset_confirm_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.reset_confirm_positive, (d, w) -> {
                    // Full audited wipe: DB, key vault, keystore key, session, prefs.
                    RetentionPolicy.wipeAllLocalData(this);
                    Intent i = new Intent(this, UnlockActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                })
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
