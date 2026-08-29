package com.example.diary;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DiaryDbHelper db;
    private DiaryAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DiaryDbHelper(this);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        emptyView = findViewById(R.id.emptyView);
        Button addButton = findViewById(R.id.addButton);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DiaryAdapter(new DiaryAdapter.Listener() {
            @Override
            public void onEntryClick(DiaryEntry entry) {
                Intent i = new Intent(MainActivity.this, EditEntryActivity.class);
                i.putExtra(EditEntryActivity.EXTRA_ENTRY_ID, entry.id);
                startActivity(i);
            }

            @Override
            public void onEntryLongClick(DiaryEntry entry) {
                db.deleteEntry(entry.id);
                refresh();
            }
        });
        recyclerView.setAdapter(adapter);

        addButton.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, EditEntryActivity.class);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<DiaryEntry> entries = db.getAllEntries();
        adapter.submit(entries);
        emptyView.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
