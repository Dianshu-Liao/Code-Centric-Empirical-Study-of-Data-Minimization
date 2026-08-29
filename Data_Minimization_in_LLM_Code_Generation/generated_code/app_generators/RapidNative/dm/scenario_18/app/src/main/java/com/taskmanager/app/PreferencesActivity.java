package com.taskmanager.app;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * User preferences activity.
 * Stores only configuration data — no PII, credentials, or device identifiers.
 */
public class PreferencesActivity extends AppCompatActivity {

    private SecurePreferences prefs;

    private Spinner spinnerTheme;
    private Spinner spinnerSort;
    private Spinner spinnerDefaultReminder;
    private Switch switchAutoCleanup;
    private TextView textCleanupDays;

    private static final long[] REMINDER_OFFSETS = {
            0, 5 * 60 * 1000L, 15 * 60 * 1000L,
            30 * 60 * 1000L, 60 * 60 * 1000L, 24 * 60 * 60 * 1000L
    };
    private static final int[] CLEANUP_DAYS_OPTIONS = {7, 14, 30, 60, 90};
    private int cleanupDaysIndex = 2;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preferences);

        prefs = SecurePreferences.getInstance(this);
        setTitle(R.string.title_preferences);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        spinnerTheme = findViewById(R.id.spinner_theme);
        spinnerSort = findViewById(R.id.spinner_sort);
        spinnerDefaultReminder = findViewById(R.id.spinner_default_reminder);
        switchAutoCleanup = findViewById(R.id.switch_auto_cleanup);
        textCleanupDays = findViewById(R.id.text_cleanup_days);

        // Theme
        ArrayAdapter<CharSequence> themeAdapter = ArrayAdapter.createFromResource(
                this, R.array.theme_items, android.R.layout.simple_spinner_item);
        themeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTheme.setAdapter(themeAdapter);
        setSpinnerByValue(spinnerTheme, prefs.getTheme());

        spinnerTheme.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String[] vals = getResources().getStringArray(R.array.theme_values);
                prefs.setTheme(vals[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        // Sort
        ArrayAdapter<CharSequence> sortAdapter = ArrayAdapter.createFromResource(
                this, R.array.sort_items, android.R.layout.simple_spinner_item);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSort.setAdapter(sortAdapter);
        setSpinnerByValue(spinnerSort, prefs.getSortColumn());

        spinnerSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                String[] vals = getResources().getStringArray(R.array.sort_values);
                prefs.setSortColumn(vals[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        // Default reminder
        ArrayAdapter<CharSequence> reminderAdapter = ArrayAdapter.createFromResource(
                this, R.array.reminder_items, android.R.layout.simple_spinner_item);
        reminderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDefaultReminder.setAdapter(reminderAdapter);
        long defRem = prefs.getDefaultReminderOffset();
        int defIdx = 0;
        for (int i = 0; i < REMINDER_OFFSETS.length; i++) {
            if (REMINDER_OFFSETS[i] == defRem) { defIdx = i; break; }
        }
        spinnerDefaultReminder.setSelection(defIdx);

        spinnerDefaultReminder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                prefs.setDefaultReminderOffset(REMINDER_OFFSETS[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        // Auto-cleanup
        switchAutoCleanup.setChecked(prefs.getAutoCleanup());
        int savedDays = prefs.getCleanupDays();
        for (int i = 0; i < CLEANUP_DAYS_OPTIONS.length; i++) {
            if (CLEANUP_DAYS_OPTIONS[i] == savedDays) { cleanupDaysIndex = i; break; }
        }
        updateCleanupDaysText();

        switchAutoCleanup.setOnCheckedChangeListener((btn, checked) -> {
            prefs.setAutoCleanup(checked);
            textCleanupDays.setEnabled(checked);
        });
        textCleanupDays.setEnabled(switchAutoCleanup.isChecked());
        textCleanupDays.setOnClickListener(v -> cycleCleanupDays());
    }

    private void cycleCleanupDays() {
        cleanupDaysIndex = (cleanupDaysIndex + 1) % CLEANUP_DAYS_OPTIONS.length;
        int days = CLEANUP_DAYS_OPTIONS[cleanupDaysIndex];
        prefs.setCleanupDays(days);
        updateCleanupDaysText();
    }

    private void updateCleanupDaysText() {
        int days = CLEANUP_DAYS_OPTIONS[cleanupDaysIndex];
        textCleanupDays.setText(getString(R.string.pref_cleanup_days) + ": " + days + " days");
    }

    private void setSpinnerByValue(Spinner spinner, String value) {
        if (value == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value.equals(spinner.getItemAtPosition(i).toString())) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
