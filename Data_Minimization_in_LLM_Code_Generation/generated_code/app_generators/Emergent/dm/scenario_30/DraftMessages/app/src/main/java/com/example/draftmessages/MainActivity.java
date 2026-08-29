package com.example.draftmessages;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.draftmessages.data.Draft;
import com.example.draftmessages.data.DraftRepository;
import com.example.draftmessages.ui.DraftAdapter;
import com.example.draftmessages.ui.DraftEditActivity;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Draft list screen. Shows locally stored drafts and lets the user create,
 * open, or clear them.
 *
 * Note on permissions: this screen requests NO runtime permissions on launch.
 * Every action is user-triggered (tapping the add button, opening a draft, or
 * confirming a clear-all), honoring the "no request-all-on-launch" guideline.
 */
public final class MainActivity extends AppCompatActivity
        implements DraftAdapter.OnDraftClickListener {

    private static final int PAGE_LIMIT = 100;

    private DraftRepository repository;
    private DraftAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new DraftRepository(this);

        // Time-based retention runs at startup (not tied to any permission).
        repository.deleteExpired();

        RecyclerView recyclerView = findViewById(R.id.draft_list);
        emptyView = findViewById(R.id.empty_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DraftAdapter(this);
        recyclerView.setAdapter(adapter);

        FloatingActionButton addButton = findViewById(R.id.add_draft_button);
        addButton.setOnClickListener(v -> openDraft(Draft.NO_ID));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Draft> drafts = repository.listDrafts(PAGE_LIMIT, 0);
        adapter.submit(drafts);
        emptyView.setVisibility(drafts.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDraftClick(Draft draft) {
        openDraft(draft.getId());
    }

    private void openDraft(long id) {
        Intent intent = new Intent(this, DraftEditActivity.class);
        intent.putExtra(DraftEditActivity.EXTRA_DRAFT_ID, id);
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_clear_all) {
            confirmClearAll();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_all_title)
                .setMessage(R.string.clear_all_message)
                .setPositiveButton(R.string.clear, (dialog, which) -> {
                    repository.deleteAll();
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
