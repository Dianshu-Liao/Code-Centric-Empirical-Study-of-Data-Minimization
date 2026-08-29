package com.example.minnotes.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.minnotes.R;
import com.example.minnotes.data.SettingsRepository;

public class SettingsActivity extends AppCompatActivity {

    private SettingsRepository settingsRepository;
    private EditText textSizeEdit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        settingsRepository = new SettingsRepository(this);

        setContentView(R.layout.activity_settings);

        textSizeEdit = findViewById(R.id.textSizeEdit);
        Button saveButton = findViewById(R.id.saveSettingsButton);

        float current = settingsRepository.getTextSizeSp();
        textSizeEdit.setText(String.valueOf((int) current));

        saveButton.setOnClickListener(v -> {
            int size = safeParseInt(textSizeEdit.getText() == null ? "" : textSizeEdit.getText().toString(), 16);
            if (size < 12) size = 12;
            if (size > 28) size = 28;
            settingsRepository.setTextSizeSp(size);
            finish();
        });
    }

    private int safeParseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }
}
