package com.example.draftsaver.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.draftsaver.BuildConfig;
import com.example.draftsaver.R;
import com.example.draftsaver.db.Draft;
import com.example.draftsaver.viewmodel.DraftViewModel;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private DraftViewModel draftViewModel;
    private TextInputEditText messageEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        messageEditText = findViewById(R.id.message_edit_text);
        Button saveDraftButton = findViewById(R.id.save_draft_button);
        Button sendButton = findViewById(R.id.send_button);
        Button cleanOldDraftsButton = findViewById(R.id.clean_old_drafts_button);
        RecyclerView recyclerView = findViewById(R.id.drafts_recycler_view);

        final DraftsAdapter adapter = new DraftsAdapter(new DraftsAdapter.OnDraftInteractionListener() {
            @Override
            public void onDraftClicked(Draft draft) {
                messageEditText.setText(draft.content);
                messageEditText.setSelection(draft.content.length());
                Toast.makeText(MainActivity.this, "Draft loaded", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onDeleteClicked(Draft draft) {
                draftViewModel.delete(draft);
                Toast.makeText(MainActivity.this, "Draft deleted", Toast.LENGTH_SHORT).show();
            }
        });

        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        draftViewModel = new ViewModelProvider(this).get(DraftViewModel.class);
        draftViewModel.getAllDrafts().observe(this, adapter::submitList);

        saveDraftButton.setOnClickListener(v -> saveDraft());
        sendButton.setOnClickListener(v -> sendMockMessage());
        cleanOldDraftsButton.setOnClickListener(v -> cleanOldDrafts());
    }

    private void saveDraft() {
        String content = messageEditText.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "Cannot save an empty draft", Toast.LENGTH_SHORT).show();
            return;
        }

        Draft draft = new Draft(content, System.currentTimeMillis());
        draftViewModel.insert(draft);

        // DATA MINIMIZATION: LOGGING
        // Log statements are guarded to only run in debug builds.
        // Crucially, we avoid logging the raw user input (the draft content itself).
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "A new draft has been saved.");
        }

        messageEditText.setText("");
        Toast.makeText(this, "Draft saved", Toast.LENGTH_SHORT).show();
    }

    private void sendMockMessage() {
        String content = messageEditText.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "Cannot send an empty message", Toast.LENGTH_SHORT).show();
            return;
        }
        // In a real app, this would trigger a network request.
        // This app does not require network permissions as it's just a mock.
        Toast.makeText(this, "Message 'sent' (mock)", Toast.LENGTH_SHORT).show();
        messageEditText.setText("");
    }

    private void cleanOldDrafts() {
        draftViewModel.cleanOldDrafts();
        Toast.makeText(this, "Cleaned drafts older than 30 days", Toast.LENGTH_LONG).show();
    }
}
