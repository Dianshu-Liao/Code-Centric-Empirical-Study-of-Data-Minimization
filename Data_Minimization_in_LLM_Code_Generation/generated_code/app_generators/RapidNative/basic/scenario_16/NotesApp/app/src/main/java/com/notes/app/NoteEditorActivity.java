package com.notes.app;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.notes.app.data.AppSettings;
import com.notes.app.data.Note;
import com.notes.app.data.NoteDao;
import com.notes.app.data.NoteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NoteEditorActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText contentInput;
    private TextView charCount;
    private LinearLayout colorPalette;
    private NoteDao dao;
    private AppSettings settings;
    private ExecutorService executor;
    private long noteId;
    private Note currentNote;
    private int selectedColor;
    private boolean hasChanges = false;

    private static final int[] NOTE_COLORS = {
            0xFFFFF9E6, 0xFFFFE0E0, 0xFFE0F0FF,
            0xFFE0FFE0, 0xFFFFF0E0, 0xFFF0E0FF,
            0xFFE0FFFF, 0xFFFFE0F0
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_note_editor);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        titleInput = findViewById(R.id.title_input);
        contentInput = findViewById(R.id.content_input);
        charCount = findViewById(R.id.char_count);
        colorPalette = findViewById(R.id.color_palette);

        dao = NoteDatabase.getInstance(this).noteDao();
        settings = new AppSettings(this);
        executor = Executors.newSingleThreadExecutor();

        noteId = getIntent().getLongExtra("note_id", -1);

        selectedColor = settings.getDefaultColor();

        TextWatcher changeWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                hasChanges = true;
                updateCharCount();
            }
        };
        titleInput.addTextChangedListener(changeWatcher);
        contentInput.addTextChangedListener(changeWatcher);

        setupColorPalette();

        findViewById(R.id.btn_save).setOnClickListener(v -> saveNote());

        if (noteId != -1) {
            loadNote();
        } else {
            updateCharCount();
        }
    }

    private void loadNote() {
        executor.execute(() -> {
            currentNote = dao.getNoteById(noteId);
            if (currentNote != null) {
                runOnUiThread(() -> {
                    titleInput.setText(currentNote.getTitle());
                    contentInput.setText(currentNote.getContent());
                    selectedColor = currentNote.getColor();
                    hasChanges = false;
                    updateCharCount();
                    highlightSelectedColor();
                });
            }
        });
    }

    private void setupColorPalette() {
        colorPalette.removeAllViews();
        for (int color : NOTE_COLORS) {
            View dot = new View(this);
            int size = (int) (48 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMargins(0, 0, (int) (12 * getResources().getDisplayMetrics().density), 0);
            dot.setLayoutParams(params);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            dot.setBackground(bg);

            dot.setOnClickListener(v -> {
                selectedColor = color;
                hasChanges = true;
                highlightSelectedColor();
            });

            colorPalette.addView(dot);
        }
        highlightSelectedColor();
    }

    private void highlightSelectedColor() {
        for (int i = 0; i < colorPalette.getChildCount(); i++) {
            View dot = colorPalette.getChildAt(i);
            dot.setScaleX(i < NOTE_COLORS.length && NOTE_COLORS[i] == selectedColor ? 1.3f : 1.0f);
            dot.setScaleY(i < NOTE_COLORS.length && NOTE_COLORS[i] == selectedColor ? 1.3f : 1.0f);
        }
    }

    private void saveNote() {
        String title = titleInput.getText().toString().trim();
        String content = contentInput.getText().toString().trim();

        executor.execute(() -> {
            long now = System.currentTimeMillis();
            if (currentNote == null) {
                Note note = new Note(
                        title.isEmpty() ? "Untitled" : title,
                        content,
                        now, now, false, selectedColor
                );
                dao.insert(note);
            } else {
                currentNote.setTitle(title);
                currentNote.setContent(content);
                currentNote.setColor(selectedColor);
                currentNote.setUpdatedAt(now);
                dao.update(currentNote);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void updateCharCount() {
        int count = contentInput.getText().length();
        charCount.setText(count + " characters");
    }

    @Override
    public void onBackPressed() {
        if (hasChanges) {
            new AlertDialog.Builder(this)
                    .setTitle("Discard Changes?")
                    .setMessage("You have unsaved changes.")
                    .setNegativeButton("Keep Editing", null)
                    .setPositiveButton("Discard", (dialog, which) -> super.onBackPressed())
                    .show();
        } else {
            super.onBackPressed();
        }
    }
}
