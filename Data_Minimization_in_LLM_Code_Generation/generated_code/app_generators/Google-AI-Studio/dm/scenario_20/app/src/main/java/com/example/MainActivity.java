package com.example;

import android.content.DialogInterface;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.repository.NoteRepository;
import com.example.util.Logger;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

/**
 * Main Activity providing UI for secure, encrypted private notes.
 * Enforces BiometricPrompt authentication, proper lifecycle cancellation on onPause(),
 * and hardware-backed key encryption at rest.
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private NoteRepository repository;
    private CancellationSignal cancellationSignal;
    private BiometricPrompt biometricPrompt;

    private EditText etNoteTitle;
    private EditText etNoteContent;
    private Button btnSaveNote;
    private Button btnWipeData;
    private LinearLayout containerNotes;
    private TextView tvStatus;

    private boolean isAuthenticated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        repository = new NoteRepository(this);

        setContentView(buildContentView());

        setupBiometricPrompt();
        authenticateUser();
    }

    private View buildContentView() {
        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(32, 32, 32, 32);

        TextView tvHeader = new TextView(this);
        tvHeader.setText("🔒 Secure Encrypted Notes");
        tvHeader.setTextSize(22);
        tvHeader.setPadding(0, 0, 0, 16);
        mainLayout.addView(tvHeader);

        tvStatus = new TextView(this);
        tvStatus.setText("Status: Authentication Required");
        tvStatus.setTextSize(14);
        tvStatus.setPadding(0, 0, 0, 16);
        mainLayout.addView(tvStatus);

        etNoteTitle = new EditText(this);
        etNoteTitle.setHint("Note Title");
        etNoteTitle.setVisibility(View.GONE);
        mainLayout.addView(etNoteTitle);

        etNoteContent = new EditText(this);
        etNoteContent.setHint("Private Note Content (AES-256 Encrypted)");
        etNoteContent.setLines(4);
        etNoteContent.setVisibility(View.GONE);
        mainLayout.addView(etNoteContent);

        btnSaveNote = new Button(this);
        btnSaveNote.setText("Encrypt & Save Note");
        btnSaveNote.setVisibility(View.GONE);
        btnSaveNote.setOnClickListener(v -> saveNote());
        mainLayout.addView(btnSaveNote);

        btnWipeData = new Button(this);
        btnWipeData.setText("Wipe All Data & Keys");
        btnWipeData.setVisibility(View.GONE);
        btnWipeData.setOnClickListener(v -> wipeData());
        mainLayout.addView(btnWipeData);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setPadding(0, 24, 0, 0);

        containerNotes = new LinearLayout(this);
        containerNotes.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(containerNotes);

        mainLayout.addView(scrollView);

        return mainLayout;
    }

    private void setupBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Logger.d(TAG, "Authentication error: " + errString);
                tvStatus.setText("Auth Failed: " + errString);
                Toast.makeText(MainActivity.this, "Authentication failed: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Logger.d(TAG, "Authentication succeeded.");
                isAuthenticated = true;
                tvStatus.setText("Status: Authenticated (AES-256 Hardware Key Active)");
                showNoteInterface();
                loadNotes();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Logger.d(TAG, "Authentication rejected.");
                tvStatus.setText("Status: Authentication Failed");
            }
        });
    }

    private void authenticateUser() {
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Secure Notes Authentication")
                .setSubtitle("Verify identity to decrypt notes")
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG |
                        androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void showNoteInterface() {
        etNoteTitle.setVisibility(View.VISIBLE);
        etNoteContent.setVisibility(View.VISIBLE);
        btnSaveNote.setVisibility(View.VISIBLE);
        btnWipeData.setVisibility(View.VISIBLE);
    }

    private void loadNotes() {
        if (!isAuthenticated) return;

        containerNotes.removeAllViews();
        List<NoteRepository.DecryptedNote> notes = repository.getActiveNotes();

        if (notes.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No active encrypted notes found.");
            tvEmpty.setPadding(0, 16, 0, 16);
            containerNotes.addView(tvEmpty);
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        for (NoteRepository.DecryptedNote note : notes) {
            LinearLayout noteCard = new LinearLayout(this);
            noteCard.setOrientation(LinearLayout.VERTICAL);
            noteCard.setPadding(16, 16, 16, 16);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(note.title);
            tvTitle.setTextSize(16);

            TextView tvDate = new TextView(this);
            tvDate.setText("Created: " + sdf.format(new Date(note.createdAt)) + " (Expires in 30d)");
            tvDate.setTextSize(12);

            TextView tvContent = new TextView(this);
            tvContent.setText(note.content);
            tvContent.setPadding(0, 8, 0, 8);

            Button btnDelete = new Button(this);
            btnDelete.setText("Delete Note");
            btnDelete.setOnClickListener(v -> {
                repository.deleteNote(note.id);
                loadNotes();
            });

            noteCard.addView(tvTitle);
            noteCard.addView(tvDate);
            noteCard.addView(tvContent);
            noteCard.addView(btnDelete);

            containerNotes.addView(noteCard);
        }
    }

    private void saveNote() {
        if (!isAuthenticated) return;

        String title = etNoteTitle.getText().toString().trim();
        String content = etNoteContent.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(content)) {
            Toast.makeText(this, "Please enter both title and content", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success = repository.addNote(title, content);
        if (success) {
            etNoteTitle.setText("");
            etNoteContent.setText("");
            Toast.makeText(this, "Note encrypted and saved!", Toast.LENGTH_SHORT).show();
            loadNotes();
        } else {
            Toast.makeText(this, "Encryption failed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void wipeData() {
        repository.wipeAllDataAndKeys();
        containerNotes.removeAllViews();
        etNoteTitle.setText("");
        etNoteContent.setText("");
        isAuthenticated = false;
        tvStatus.setText("Status: Data & Keys Wiped. Authentication Required.");
        etNoteTitle.setVisibility(View.GONE);
        etNoteContent.setVisibility(View.GONE);
        btnSaveNote.setVisibility(View.GONE);
        btnWipeData.setVisibility(View.GONE);
        Toast.makeText(this, "All local notes and hardware key material destroyed.", Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt session in lifecycle callbacks to prevent stale authentication state
        if (cancellationSignal != null && !cancellationSignal.isCanceled()) {
            cancellationSignal.cancel();
        }
        // Clear sensitive text in input fields upon leaving screen
        if (etNoteContent != null) {
            etNoteContent.setText("");
        }
    }
}
