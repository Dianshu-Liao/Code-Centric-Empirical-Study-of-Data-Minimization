package com.diary.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ViewEntryActivity extends AppCompatActivity {

    private DiaryDatabaseHelper dbHelper;
    private TextView tvTitle, tvContent, tvDate, tvMood;
    private MaterialButton btnEdit, btnDelete;
    private MaterialToolbar toolbar;
    private long entryId;
    private DiaryEntry entry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_entry);

        dbHelper = new DiaryDatabaseHelper(this);
        tvTitle = findViewById(R.id.tv_title);
        tvContent = findViewById(R.id.tv_content);
        tvDate = findViewById(R.id.tv_date);
        tvMood = findViewById(R.id.tv_mood);
        btnEdit = findViewById(R.id.btn_edit);
        btnDelete = findViewById(R.id.btn_delete);
        toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        entryId = getIntent().getLongExtra("entry_id", -1);
        if (entryId == -1) {
            Toast.makeText(this, "Entry not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadEntry();

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(ViewEntryActivity.this, AddEditEntryActivity.class);
            intent.putExtra("entry_id", entryId);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            dbHelper.deleteEntry(entryId);
            Toast.makeText(this, "Entry deleted", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEntry();
    }

    private void loadEntry() {
        entry = dbHelper.getEntry(entryId);
        if (entry == null) {
            Toast.makeText(this, "Entry not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        toolbar.setTitle(entry.getTitle());
        tvTitle.setText(entry.getTitle());
        tvContent.setText(entry.getContent());

        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, MMMM dd, yyyy 'at' hh:mm a", Locale.getDefault());
        tvDate.setText("Created: " + sdf.format(new Date(entry.getCreatedAt())));

        if (entry.getMood() != null && !entry.getMood().isEmpty()) {
            tvMood.setText(entry.getMoodEmoji() + " " + entry.getMood());
            tvMood.setVisibility(android.view.View.VISIBLE);
        } else {
            tvMood.setVisibility(android.view.View.GONE);
        }
    }
}
