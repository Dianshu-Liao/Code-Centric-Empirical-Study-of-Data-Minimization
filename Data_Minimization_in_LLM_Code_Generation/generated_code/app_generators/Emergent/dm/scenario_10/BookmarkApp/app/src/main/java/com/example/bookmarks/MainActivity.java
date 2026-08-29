package com.example.bookmarks;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.crypto.CryptoManager;
import com.example.bookmarks.data.BookmarkDbHelper;
import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.data.SessionManager;
import com.example.bookmarks.model.Bookmark;
import com.example.bookmarks.ui.BookmarkAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Single-screen bookmark manager.
 *
 * PERMISSION HYGIENE:
 * - No permission is requested in onCreate or any lifecycle callback.
 * - The only sensitive gate (biometric unlock) is a platform-mediated
 *   BiometricPrompt tied to viewing the user's own data; it is started
 *   from user-facing lifecycle intent and cancelled in onPause().
 */
public final class MainActivity extends AppCompatActivity {

    private BookmarkRepository repository;
    private SessionManager sessionManager;
    private BookmarkAdapter adapter;

    private RecyclerView recycler;
    private TextView emptyView;
    private FloatingActionButton fab;

    private BiometricPrompt biometricPrompt;
    private boolean unlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.app_name);
        setSupportActionBar(toolbar);

        CryptoManager crypto = new CryptoManager();
        BookmarkDbHelper db = new BookmarkDbHelper(this, crypto);
        repository = new BookmarkRepository(db);
        sessionManager = new SessionManager(this, db, crypto);

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.empty_view);
        fab = findViewById(R.id.fab_add);

        adapter = new BookmarkAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        fab.setOnClickListener(v -> showAddDialog());

        setupBiometric();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Content stays hidden until the user authenticates.
        if (!unlocked) {
            requestUnlock();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale auth state.
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
        // Re-lock so content requires auth again when returning.
        unlocked = false;
        setContentVisible(false);
    }

    // ---- Biometric unlock -------------------------------------------------

    private void setupBiometric() {
        biometricPrompt = new BiometricPrompt(this,
                ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        unlocked = true;
                        setContentVisible(true);
                        refresh();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        setContentVisible(false);
                        emptyView.setText(R.string.locked);
                        emptyView.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void requestUnlock() {
        int can = BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        if (can != BiometricManager.BIOMETRIC_SUCCESS) {
            // No biometric/credential available: fall back to showing content
            // (no biometric feature to enforce on this device).
            unlocked = true;
            setContentVisible(true);
            refresh();
            return;
        }
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock_title))
                .setSubtitle(getString(R.string.unlock_subtitle))
                .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                                | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        biometricPrompt.authenticate(info);
    }

    private void setContentVisible(boolean visible) {
        recycler.setVisibility(visible ? View.VISIBLE : View.GONE);
        fab.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    // ---- Data flow --------------------------------------------------------

    private void refresh() {
        repository.loadCached(new BookmarkRepository.Callback<List<Bookmark>>() {
            @Override
            public void onResult(List<Bookmark> value) {
                runOnUiThread(() -> render(value));
            }

            @Override
            public void onError(Exception e) {
                // Ignore; sync below will attempt a fresh pull.
            }
        });

        repository.sync(new BookmarkRepository.Callback<List<Bookmark>>() {
            @Override
            public void onResult(List<Bookmark> value) {
                runOnUiThread(() -> render(value));
            }

            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Sync unavailable", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void render(List<Bookmark> items) {
        adapter.submit(items);
        boolean empty = items.isEmpty();
        emptyView.setText(R.string.empty);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ---- Add bookmark -----------------------------------------------------

    private void showAddDialog() {
        View form = getLayoutInflater().inflate(R.layout.dialog_add_bookmark, null);
        EditText titleInput = form.findViewById(R.id.input_title);
        EditText urlInput = form.findViewById(R.id.input_url);
        EditText noteInput = form.findViewById(R.id.input_note);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_bookmark)
                .setView(form)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String title = titleInput.getText().toString().trim();
                    String url = urlInput.getText().toString().trim();
                    String note = noteInput.getText().toString().trim();
                    if (title.isEmpty() || url.isEmpty()) {
                        Toast.makeText(this, "Title and URL required",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    saveBookmark(title, url, note);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveBookmark(String title, String url, String note) {
        repository.save(title, url, note, new BookmarkRepository.Callback<Bookmark>() {
            @Override
            public void onResult(Bookmark value) {
                runOnUiThread(MainActivity.this::refresh);
            }

            @Override
            public void onError(Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "Could not save bookmark", Toast.LENGTH_SHORT).show());
            }
        });
    }

    // ---- Logout / cleanup -------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, R.string.logout)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == 1) {
            // User-triggered cleanup across ALL local storage locations.
            sessionManager.logout();
            adapter.submit(java.util.Collections.emptyList());
            unlocked = false;
            setContentVisible(false);
            emptyView.setText(R.string.locked);
            emptyView.setVisibility(View.VISIBLE);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
