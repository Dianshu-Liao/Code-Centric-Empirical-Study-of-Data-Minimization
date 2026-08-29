package com.example;

import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.db.TaskRepository;
import com.example.model.UserPreferences;
import com.example.security.SecurePreferencesManager;
import com.example.util.Logger;

/**
 * Settings Activity for configuring local privacy and data retention preferences.
 * Implements full data clearance and systematic retention policy configuration.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final String TAG = "SettingsActivity";

    private SecurePreferencesManager preferencesManager;
    private TaskRepository repository;

    private RadioGroup rgRetentionDays;
    private RadioButton rb7Days, rb30Days, rb90Days;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferencesManager = new SecurePreferencesManager(this);
        repository = new TaskRepository(this);

        rgRetentionDays = findViewById(R.id.rg_retention_days);
        rb7Days = findViewById(R.id.rb_retention_7);
        rb30Days = findViewById(R.id.rb_retention_30);
        rb90Days = findViewById(R.id.rb_retention_90);
        Button btnClearData = findViewById(R.id.btn_clear_data);

        UserPreferences currentPrefs = preferencesManager.getUserPreferences();
        int currentDays = currentPrefs.getAutoDeleteCompletedDays();

        if (currentDays == 7) rb7Days.setChecked(true);
        else if (currentDays == 90) rb90Days.setChecked(true);
        else rb30Days.setChecked(true);

        rgRetentionDays.setOnCheckedChangeListener((group, checkedId) -> {
            int selectedDays = 30;
            if (checkedId == R.id.rb_retention_7) selectedDays = 7;
            else if (checkedId == R.id.rb_retention_90) selectedDays = 90;

            preferencesManager.saveAutoDeleteDays(selectedDays);
            Toast.makeText(SettingsActivity.this, "Retention policy updated to " + selectedDays + " days", Toast.LENGTH_SHORT).show();
            Logger.d(TAG, "Updated auto-delete TTL to " + selectedDays + " days.");
        });

        btnClearData.setOnClickListener(v -> showClearDataConfirmationDialog());
    }

    private void showClearDataConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_all_data)
                .setMessage(R.string.clear_data_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    // Wipe all local tasks
                    repository.clearAllTasks();
                    // Wipe encrypted preferences and AndroidKeyStore keys
                    preferencesManager.clearAllData();

                    Toast.makeText(SettingsActivity.this, "All local data successfully cleared.", Toast.LENGTH_LONG).show();
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
