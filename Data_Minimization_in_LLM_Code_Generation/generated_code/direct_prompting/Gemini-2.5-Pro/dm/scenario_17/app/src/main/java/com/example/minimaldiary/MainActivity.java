package com.example.minimaldiary;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.minimaldiary.database.AppDatabase;
import com.example.minimaldiary.database.DiaryEntry;
import com.example.minimaldiary.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DiaryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);

        setupRecyclerView();

        AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
        db.diaryEntryDao().getAllEntries().observe(this, entries -> {
            adapter.submitList(entries);
            if (entries == null || entries.isEmpty()) {
                binding.recyclerViewEntries.setVisibility(View.GONE);
                binding.textViewEmpty.setVisibility(View.VISIBLE);
            } else {
                binding.recyclerViewEntries.setVisibility(View.VISIBLE);
                binding.textViewEmpty.setVisibility(View.GONE);
            }
        });

        binding.fabAddEntry.setOnClickListener(view -> {
            // DATA MINIMIZATION: Permission requests are not bundled on launch.
            // This action is explicitly tied to a user-initiated feature (tapping the FAB).
            // In this app, no permission is needed, but it follows the principle.
            Intent intent = new Intent(MainActivity.this, EntryActivity.class);
            startActivity(intent);
        });
    }

    private void setupRecyclerView() {
        binding.recyclerViewEntries.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewEntries.setHasFixedSize(true);

        adapter = new DiaryAdapter(entry -> {
            Intent intent = new Intent(MainActivity.this, EntryActivity.class);
            intent.putExtra(EntryActivity.EXTRA_ENTRY_ID, entry.id);
            startActivity(intent);
        });
        binding.recyclerViewEntries.setAdapter(adapter);
    }
}
