package com.example.taskmanager;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

import com.example.taskmanager.prefs.PreferenceManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Screen for editing locally-stored user preferences.
 */
public class SettingsActivity extends AppCompatActivity {

    private PreferenceManager prefs;

    private TextInputEditText usernameInput;
    private SwitchMaterial darkModeSwitch;
    private SwitchMaterial notificationsSwitch;
    private Spinner defaultPrioritySpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PreferenceManager(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        usernameInput = findViewById(R.id.input_username);
        darkModeSwitch = findViewById(R.id.switch_dark_mode);
        notificationsSwitch = findViewById(R.id.switch_notifications);
        defaultPrioritySpinner = findViewById(R.id.spinner_default_priority);

        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(
                this, R.array.priority_levels, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        defaultPrioritySpinner.setAdapter(priorityAdapter);

        // Load current values.
        usernameInput.setText(prefs.getUsername());
        darkModeSwitch.setChecked(prefs.isDarkModeEnabled());
        notificationsSwitch.setChecked(prefs.areNotificationsEnabled());
        defaultPrioritySpinner.setSelection(prefs.getDefaultPriority());

        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setDarkModeEnabled(isChecked);
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO);
        });

        notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.setNotificationsEnabled(isChecked));

        findViewById(R.id.button_save_settings).setOnClickListener(this::onSave);
    }

    private void onSave(View v) {
        String username = usernameInput.getText() == null
                ? "" : usernameInput.getText().toString().trim();
        prefs.setUsername(TextUtils.isEmpty(username) ? "" : username);
        prefs.setDefaultPriority(defaultPrioritySpinner.getSelectedItemPosition());

        Snackbar.make(v, R.string.settings_saved, Snackbar.LENGTH_SHORT).show();
        v.postDelayed(this::finish, 600);
    }
}
