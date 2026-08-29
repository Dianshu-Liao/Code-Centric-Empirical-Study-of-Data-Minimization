package com.example.securenotes;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.securenotes.data.NotesRepository;
import com.example.securenotes.security.BiometricGate;
import com.example.securenotes.settings.SettingsManager;
import com.example.securenotes.ui.NotesAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

/**
 * Notes list + entry point.
 *
 * Compliance note: the biometric prompt below is gated on a user-enabled
 * setting. It is NOT a "request-all-on-launch" strategy — the app is fully
 * usable with no permissions unless the user opts into the lock feature.
 */
public final class MainActivity extends AppCompatActivity {

    private NotesRepository repository;
    private SettingsManager settings;
    private BiometricGate biometricGate;
    private NotesAdapter adapter;

    private RecyclerView recycler;
    private TextView emptyView;

    private boolean unlockedThisSession = false;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> loadNotes());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        applyTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new NotesRepository(this);
        biometricGate = new BiometricGate(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recycler = findViewById(R.id.notes_recycler);
        emptyView = findViewById(R.id.empty_view);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotesAdapter(note -> openEditor(note.id));
        recycler.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> openEditor(-1L));

        // Compliance: enforce time-based retention on entry.
        repository.purgeExpired(settings.getRetentionDays());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (settings.isBiometricLock() && !unlockedThisSession) {
            lockContent();
            biometricGate.authenticate(
                    getString(R.string.biometric_prompt_title),
                    getString(R.string.biometric_prompt_subtitle),
                    getString(R.string.biometric_cancel),
                    new BiometricGate.Callback() {
                        @Override
                        public void onUnlocked() {
                            unlockedThisSession = true;
                            unlockContent();
                            loadNotes();
                        }

                        @Override
                        public void onUnavailable(String reason) {
                            // Feature can't run here; don't dead-end the user.
                            unlockedThisSession = true;
                            unlockContent();
                            loadNotes();
                        }

                        @Override
                        public void onFailed() {
                            finish();
                        }
                    });
        } else {
            unlockContent();
            loadNotes();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Compliance: tear down any stale biometric session.
        biometricGate.cancel();
        // Re-lock on next foreground if the lock feature is on.
        if (settings.isBiometricLock()) {
            unlockedThisSession = false;
        }
    }

    private void applyTheme() {
        AppCompatDelegate.setDefaultNightMode(settings.isDarkTheme()
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }

    private void lockContent() {
        recycler.setVisibility(View.INVISIBLE);
        emptyView.setVisibility(View.GONE);
    }

    private void unlockContent() {
        recycler.setVisibility(View.VISIBLE);
    }

    private void loadNotes() {
        java.util.List<com.example.securenotes.data.Note> notes = repository.getNotesPage(0);
        adapter.submit(notes);
        emptyView.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openEditor(long noteId) {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.putExtra(NoteEditActivity.EXTRA_NOTE_ID, noteId);
        editLauncher.launch(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
