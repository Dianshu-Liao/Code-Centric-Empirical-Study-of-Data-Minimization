package com.example.notesapp;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import com.example.notesapp.prefs.SettingsManager;

/**
 * Screen for editing locally stored app settings (SharedPreferences).
 */
public class SettingsActivity extends AppCompatActivity {

    private SettingsManager settings;
    private EditText nameInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.title_settings);

        settings = new SettingsManager(this);

        nameInput = findViewById(R.id.input_name);
        nameInput.setText(settings.getUserName());

        SwitchCompat darkModeSwitch = findViewById(R.id.switch_dark_mode);
        darkModeSwitch.setChecked(settings.isDarkMode());
        darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setDarkMode(isChecked);
            AppCompatDelegate.setDefaultNightMode(isChecked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });

        SwitchCompat sortSwitch = findViewById(R.id.switch_sort);
        sortSwitch.setChecked(settings.isSortAscending());
        sortSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                settings.setSortAscending(isChecked));
    }

    private void saveName() {
        settings.setUserName(nameInput.getText().toString().trim());
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveName();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            saveName();
            Toast.makeText(this, R.string.msg_settings_saved, Toast.LENGTH_SHORT).show();
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
