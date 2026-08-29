package com.example.privatenotes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class NotesActivity extends AppCompatActivity {

    private static final String PREF_NAME = "private_notes_prefs";
    private static final String KEY_NOTE = "note_text";

    private SharedPreferences preferences;
    private EditText notesInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        preferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        setContentView(createContentView());
        loadNote();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveNote();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) {
            finish();
        }
    }

    private View createContentView() {
        int padding = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setGravity(Gravity.TOP);

        TextView titleText = new TextView(this);
        titleText.setText("Your Private Notes");
        titleText.setTextSize(24f);
        root.addView(titleText);

        notesInput = new EditText(this);
        notesInput.setHint("Write your private notes here...");
        notesInput.setMinLines(10);
        notesInput.setGravity(Gravity.TOP | Gravity.START);
        notesInput.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        );
        LinearLayout.LayoutParams notesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0
        );
        notesParams.weight = 1f;
        notesParams.topMargin = dp(12);
        root.addView(notesInput, notesParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, dp(12), 0, 0);

        Button saveButton = new Button(this);
        saveButton.setText("Save");
        saveButton.setOnClickListener(v -> {
            saveNote();
            Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
        });
        actions.addView(saveButton);

        Button lockButton = new Button(this);
        lockButton.setText("Lock");
        lockButton.setOnClickListener(v -> finish());
        actions.addView(lockButton);

        root.addView(actions);
        return root;
    }

    private void loadNote() {
        String savedNote = preferences.getString(KEY_NOTE, "");
        notesInput.setText(savedNote);
    }

    private void saveNote() {
        preferences.edit()
                .putString(KEY_NOTE, notesInput.getText().toString())
                .apply();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
