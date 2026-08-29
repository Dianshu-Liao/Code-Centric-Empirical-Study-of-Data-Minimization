package com.example.diary;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import android.widget.TextView;

/**
 * Home screen: shows the list of diary entries and lets the user add new ones.
 */
public class MainActivity extends AppCompatActivity {

    private DiaryViewModel viewModel;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setSupportActionBar(findViewById(R.id.toolbar));

        emptyView = findViewById(R.id.text_empty);

        RecyclerView recyclerView = findViewById(R.id.recycler_entries);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        final DiaryAdapter adapter = new DiaryAdapter(this::openEntry);
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(DiaryViewModel.class);
        viewModel.getAllEntries().observe(this, entries -> {
            adapter.submitList(entries);
            boolean empty = entries == null || entries.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        });

        // Swipe to delete.
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                final DiaryEntry deleted = adapter.getEntryAt(vh.getBindingAdapterPosition());
                viewModel.delete(deleted);
                Snackbar.make(findViewById(R.id.root), R.string.entry_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> viewModel.insert(deleted))
                        .show();
            }
        }).attachToRecyclerView(recyclerView);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, EditEntryActivity.class)));
    }

    private void openEntry(DiaryEntry entry) {
        Intent intent = new Intent(this, EditEntryActivity.class);
        intent.putExtra(EditEntryActivity.EXTRA_ID, entry.getId());
        intent.putExtra(EditEntryActivity.EXTRA_TEXT, entry.getText());
        intent.putExtra(EditEntryActivity.EXTRA_MOOD, entry.getMood());
        intent.putExtra(EditEntryActivity.EXTRA_TIMESTAMP, entry.getTimestamp());
        startActivity(intent);
    }
}
