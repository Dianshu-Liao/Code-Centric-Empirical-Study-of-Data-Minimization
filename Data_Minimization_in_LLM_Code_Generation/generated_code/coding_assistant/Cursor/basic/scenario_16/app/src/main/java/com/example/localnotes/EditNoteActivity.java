package com.example.localnotes;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class EditNoteActivity extends AppCompatActivity {
    public static final String EXTRA_NOTE_ID = "extra_note_id";
    public static final String EXTRA_CHANGED = "extra_changed";

    private EditText titleInput;
    private EditText contentInput;
    private NotesDbHelper dbHelper;
    private long noteId = -1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new NotesDbHelper(this);
        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        setTitle(noteId > 0 ? "Edit Note" : "New Note");
        setContentView(buildView());

        if (noteId > 0) {
            loadNote();
        }
    }

    private View buildView() {
        int spacing = dp(10);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(spacing, spacing, spacing, spacing);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        titleInput = new EditText(this);
        titleInput.setHint("Title");
        root.addView(titleInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        contentInput = new EditText(this);
        contentInput.setHint("Write your note...");
        contentInput.setMinLines(10);
        contentInput.setGravity(android.view.Gravity.TOP);
        contentInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0
        );
        contentParams.weight = 1;
        contentParams.topMargin = spacing;
        root.addView(contentInput, contentParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actionsParams.topMargin = spacing;
        root.addView(actions, actionsParams);

        Button saveButton = new Button(this);
        saveButton.setText("Save");
        saveButton.setOnClickListener(v -> saveNote());
        actions.addView(saveButton, weightParams(1f, spacing));

        Button cancelButton = new Button(this);
        cancelButton.setText("Cancel");
        cancelButton.setOnClickListener(v -> finish());
        actions.addView(cancelButton, weightParams(1f, 0));

        return root;
    }

    private void loadNote() {
        Note note = dbHelper.getNoteById(noteId);
        if (note == null) {
            Toast.makeText(this, "Note not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        titleInput.setText(note.getTitle());
        contentInput.setText(note.getContent());
    }

    private void saveNote() {
        String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
        String content = contentInput.getText() == null ? "" : contentInput.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Title cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "Content cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean changed;
        if (noteId > 0) {
            changed = dbHelper.updateNote(noteId, title, content) > 0;
        } else {
            changed = dbHelper.insertNote(title, content) > 0;
        }

        Intent data = new Intent();
        data.putExtra(EXTRA_CHANGED, changed);
        setResult(RESULT_OK, data);
        finish();
    }

    private LinearLayout.LayoutParams weightParams(float weight, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.weight = weight;
        params.rightMargin = rightMargin;
        return params;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
