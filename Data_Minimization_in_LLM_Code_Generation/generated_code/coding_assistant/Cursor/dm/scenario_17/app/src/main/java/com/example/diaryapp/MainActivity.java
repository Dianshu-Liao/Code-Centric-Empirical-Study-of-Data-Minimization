package com.example.diaryapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity implements DiaryAdapter.OnEntryActionListener {
    private static final int REQUEST_EDIT = 1001;

    private DiaryRepository repository;
    private DiaryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new DiaryRepository(this);

        RecyclerView recyclerView = findViewById(R.id.recycler_entries);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DiaryAdapter(this);
        recyclerView.setAdapter(adapter);

        Button addButton = findViewById(R.id.btn_add_entry);
        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, EntryEditActivity.class);
            startActivityForResult(intent, REQUEST_EDIT);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEntries();
    }

    @Override
    public void onEntryClick(DiaryEntry entry) {
        Intent intent = new Intent(this, EntryEditActivity.class);
        intent.putExtra(EntryEditActivity.EXTRA_ENTRY_ID, entry.getId());
        startActivityForResult(intent, REQUEST_EDIT);
    }

    @Override
    public void onEntryLongClick(DiaryEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deleteEntry(entry.getId());
                    loadEntries();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EDIT) {
            loadEntries();
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadEntries() {
        List<DiaryEntry> entries = repository.getRecentEntries(200);
        adapter.submitList(entries);
    }
}
