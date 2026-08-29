package com.example.localnotes;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {
    public static final String EXTRA_SETTINGS_CHANGED = "extra_settings_changed";

    private SettingsManager settingsManager;
    private TextView textSizeLabel;
    private int textSizeSp;
    private boolean sortNewestFirst;
    private boolean changed;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settingsManager = new SettingsManager(this);
        textSizeSp = settingsManager.getTextSizeSp();
        sortNewestFirst = settingsManager.isSortNewestFirst();
        setTitle("Settings");
        setContentView(buildView());
    }

    private LinearLayout buildView() {
        int spacing = dp(10);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(spacing, spacing, spacing, spacing);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        textSizeLabel = new TextView(this);
        updateTextSizeLabel();
        root.addView(textSizeLabel);

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(14);
        seekBar.setProgress(textSizeSp - 12);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                textSizeSp = 12 + progress;
                updateTextSizeLabel();
                changed = true;
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        root.addView(seekBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        Switch sortSwitch = new Switch(this);
        sortSwitch.setText("Sort newest first");
        sortSwitch.setChecked(sortNewestFirst);
        sortSwitch.setOnCheckedChangeListener((CompoundButton buttonView, boolean isChecked) -> {
            sortNewestFirst = isChecked;
            changed = true;
        });
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        switchParams.topMargin = spacing;
        root.addView(sortSwitch, switchParams);

        Button saveButton = new Button(this);
        saveButton.setText("Save Settings");
        saveButton.setOnClickListener(v -> saveAndFinish());
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        saveParams.topMargin = spacing;
        root.addView(saveButton, saveParams);

        return root;
    }

    private void updateTextSizeLabel() {
        textSizeLabel.setText("Note title size: " + textSizeSp + "sp");
        textSizeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
    }

    private void saveAndFinish() {
        settingsManager.setTextSizeSp(textSizeSp);
        settingsManager.setSortNewestFirst(sortNewestFirst);
        getIntent().putExtra(EXTRA_SETTINGS_CHANGED, changed);
        setResult(RESULT_OK, getIntent());
        finish();
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
