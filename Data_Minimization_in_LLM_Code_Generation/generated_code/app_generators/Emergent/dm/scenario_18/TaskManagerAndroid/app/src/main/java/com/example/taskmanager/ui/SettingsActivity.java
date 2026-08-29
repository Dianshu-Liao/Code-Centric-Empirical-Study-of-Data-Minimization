package com.example.taskmanager.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanager.R;
import com.example.taskmanager.data.RetentionManager;
import com.example.taskmanager.prefs.UserPreferences;
import com.example.taskmanager.security.BiometricAuthenticator;

/**
 * User preferences screen: toggle the biometric app-lock and perform a full
 * local wipe (logout / reset), which clears the DB, preferences, cache and
 * invalidates AndroidKeyStore keys.
 */
public class SettingsActivity extends AppCompatActivity {

    private UserPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        preferences = UserPreferences.get(this);

        Switch biometricSwitch = findViewById(R.id.switch_biometric);
        biometricSwitch.setChecked(preferences.biometricLock());
        biometricSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (checked && !new BiometricAuthenticator().canAuthenticate(this)) {
                Toast.makeText(this, R.string.no_biometric, Toast.LENGTH_SHORT).show();
                button.setChecked(false);
                return;
            }
            preferences.setBiometricLock(checked);
        });

        Button wipe = findViewById(R.id.btn_wipe);
        wipe.setOnClickListener(v -> {
            new RetentionManager(this).wipeAllUserData(this);
            Toast.makeText(this, R.string.data_wiped, Toast.LENGTH_SHORT).show();
        });
    }
}
