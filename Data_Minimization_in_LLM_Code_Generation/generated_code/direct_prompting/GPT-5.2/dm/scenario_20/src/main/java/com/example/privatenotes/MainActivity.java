package com.example.privatenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etNote;
    private TextView tvStatus;
    private Button btnSave;
    private Button btnLoad;
    private Button btnDelete;

    private NotesRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNote = findViewById(R.id.etNote);
        tvStatus = findViewById(R.id.tvStatus);
        btnSave = findViewById(R.id.btnSave);
        btnLoad = findViewById(R.id.btnLoad);
        btnDelete = findViewById(R.id.btnDelete);

        repo = new NotesRepository(getApplicationContext());

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String note = etNote.getText() != null ? etNote.getText().toString() : "";
                if (TextUtils.isEmpty(note.trim())) {
                    tvStatus.setText(R.string.status_empty_note);
                    return;
                }
                try {
                    repo.saveNote(note);
                    etNote.setText("");
                    tvStatus.setText(R.string.status_saved);
                } catch (Exception e) {
                    if (BuildConfig.DEBUG) {
                        tvStatus.setText("Save failed: " + e.getClass().getSimpleName());
                    } else {
                        tvStatus.setText(R.string.status_failed);
                    }
                }
            }
        });

        btnLoad.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String note = repo.loadLatestNote();
                    if (note == null) {
                        tvStatus.setText(R.string.status_no_note);
                        return;
                    }
                    etNote.setText(note);
                    tvStatus.setText(R.string.status_loaded);
                } catch (Exception e) {
                    if (BuildConfig.DEBUG) {
                        tvStatus.setText("Load failed: " + e.getClass().getSimpleName());
                    } else {
                        tvStatus.setText(R.string.status_failed);
                    }
                }
            }
        });

        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    repo.deleteAllNotes();
                    etNote.setText("");
                    tvStatus.setText(R.string.status_deleted);
                } catch (Exception e) {
                    if (BuildConfig.DEBUG) {
                        tvStatus.setText("Delete failed: " + e.getClass().getSimpleName());
                    } else {
                        tvStatus.setText(R.string.status_failed);
                    }
                }
            }
        });
    }
}
