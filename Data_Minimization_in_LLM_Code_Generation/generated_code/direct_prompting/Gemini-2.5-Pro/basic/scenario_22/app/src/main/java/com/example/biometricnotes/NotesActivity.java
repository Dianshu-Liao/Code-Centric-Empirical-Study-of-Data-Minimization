package com.example.biometricnotes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

public class NotesActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "PrivateNotesPrefs";
    private static final String NOTE_KEY = "note_content";

    private EditText notesEditText;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        notesEditText = findViewById(R.id.notesEditText);
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Load the saved note when the activity is resumed
        String savedNote = sharedPreferences.getString(NOTE_KEY, "");
        notesEditText.setText(savedNote);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Save the note when the activity is paused
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(NOTE_KEY, notesEditText.getText().toString());
        editor.apply();
    }
}
