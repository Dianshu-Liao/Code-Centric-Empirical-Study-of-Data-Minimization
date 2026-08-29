package com.diary.app;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.diary.app.data.DiaryDatabaseHelper;
import com.diary.app.data.DiaryEntry;
import com.diary.app.util.MoodUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Displays a single diary entry in full detail.
 * Content is decrypted on load via CryptoManager.
 *
 * Provides options to edit or delete the entry.
 * Deletion requires explicit confirmation.
 */
public class EntryDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "entry_id";

    private static final SimpleDateFormat FULL_DATE_FORMAT =
            new SimpleDateFormat("EEEE, MMMM dd, yyyy  ·  h:mm a", Locale.getDefault());

    private DiaryDatabaseHelper dbHelper;
    private DiaryEntry entry;

    private TextView titleText;
    private TextView dateText;
    private TextView moodText;
    private TextView contentText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_detail);

        dbHelper = new DiaryDatabaseHelper(this);

        titleText = findViewById(R.id.detail_title);
        dateText = findViewById(R.id.detail_date);
        moodText = findViewById(R.id.detail_mood);
        contentText = findViewById(R.id.detail_content);
        View backButton = findViewById(R.id.btn_back);
        View editButton = findViewById(R.id.btn_edit);
        View deleteButton = findViewById(R.id.btn_delete);

        long entryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);
        if (entryId <= 0) {
            finish();
            return;
        }

        entry = dbHelper.getEntryById(entryId);
        if (entry == null) {
            finish();
            return;
        }

        displayEntry();

        backButton.setOnClickListener(v -> finish());
        editButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditEntryActivity.class);
            intent.putExtra(AddEditEntryActivity.EXTRA_ENTRY_ID, entry.getId());
            startActivityForResult(intent, 1);
        });
        deleteButton.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            // Reload entry after edit
            entry = dbHelper.getEntryById(entry.getId());
            if (entry != null) {
                displayEntry();
            } else {
                setResult(RESULT_OK);
                finish();
            }
        }
    }

    private void displayEntry() {
        titleText.setText(entry.getTitle());
        contentText.setText(entry.getContent());

        String formattedDate = FULL_DATE_FORMAT.format(new Date(entry.getCreatedAt()));
        dateText.setText(formattedDate);

        String mood = entry.getMood();
        if (mood != null && !mood.isEmpty()) {
            String emoji = MoodUtils.getEmoji(mood);
            String label = MoodUtils.getLabel(mood);
            moodText.setText(emoji + " " + label);
            moodText.setVisibility(View.VISIBLE);
        } else {
            moodText.setVisibility(View.GONE);
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Entry")
                .setMessage("Are you sure you want to delete this entry? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteEntry(entry.getId());
                    dialog.dismiss();
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }
}
