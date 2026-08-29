package com.example.diary.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.diary.R;
import com.example.diary.data.DiaryEntry;
import com.example.diary.data.DiaryRepository;
import com.example.diary.security.BiometricAuthenticator;
import com.example.diary.security.CryptoManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Entry list screen.
 *
 * On resume the list is hidden behind an "unlock" overlay when device biometrics are
 * available; content is revealed only after a user-initiated authentication. This is the
 * single user-triggered entry point for the biometric prompt — it is never fired from a
 * launcher or lifecycle callback without the user tapping "Unlock".
 */
public class MainActivity extends AppCompatActivity implements EntryAdapter.OnEntryClickListener {

    private DiaryRepository repository;
    private EntryAdapter adapter;
    private BiometricAuthenticator authenticator;

    private View lockOverlay;
    private View unlockButton;
    private RecyclerView recyclerView;
    private TextView emptyView;

    private boolean unlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        repository = DiaryRepository.getInstance(this);
        authenticator = new BiometricAuthenticator(this);

        recyclerView = findViewById(R.id.recycler_entries);
        emptyView = findViewById(R.id.empty_view);
        lockOverlay = findViewById(R.id.lock_overlay);
        unlockButton = findViewById(R.id.unlock_button);

        adapter = new EntryAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> openEditor(-1));

        // User-initiated unlock only.
        unlockButton.setOnClickListener(v -> promptUnlock());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (unlocked || !BiometricAuthenticator.canAuthenticate(this)) {
            // No lock available -> content is still encrypted at rest; show directly.
            unlocked = true;
            showContent();
        } else {
            showLock();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale authentication state.
        authenticator.cancel();
        // Re-lock when leaving the screen so a returning user must re-authenticate.
        if (BiometricAuthenticator.canAuthenticate(this)) {
            unlocked = false;
        }
    }

    private void promptUnlock() {
        authenticator.authenticate(new BiometricAuthenticator.Callback() {
            @Override
            public void onAuthenticated() {
                unlocked = true;
                showContent();
            }

            @Override
            public void onError(@NonNull String reason) {
                // Keep the lock overlay visible; the user can retry via the button.
            }
        });
    }

    private void showLock() {
        lockOverlay.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);
    }

    private void showContent() {
        lockOverlay.setVisibility(View.GONE);
        loadEntries();
    }

    private void loadEntries() {
        List<DiaryEntry> entries =
                repository.loadPage(DiaryRepository.DEFAULT_PAGE_SIZE, 0);
        adapter.setItems(entries);
        boolean empty = entries.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void openEditor(long entryId) {
        Intent intent = new Intent(this, EntryEditActivity.class);
        if (entryId >= 0) {
            intent.putExtra(EntryEditActivity.EXTRA_ENTRY_ID, entryId);
        }
        startActivity(intent);
    }

    @Override
    public void onEntryClick(@NonNull DiaryEntry entry) {
        openEditor(entry.getId());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_delete_all) {
            confirmDeleteAll();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_all_title)
                .setMessage(R.string.delete_all_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    // Account-reset analog: wipe all local content AND invalidate keys so
                    // key material does not outlive the data it protected.
                    repository.deleteAll();
                    CryptoManager.invalidateAllKeys();
                    loadEntries();
                })
                .show();
    }
}
