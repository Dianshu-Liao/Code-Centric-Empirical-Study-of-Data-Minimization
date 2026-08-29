package com.example.draftmessenger;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText messageInput;
    private TextView statusText;
    private DraftStore draftStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        draftStore = new DraftStore(this);
        messageInput = findViewById(R.id.messageInput);
        statusText = findViewById(R.id.statusText);
        Button saveDraftButton = findViewById(R.id.saveDraftButton);
        Button sendButton = findViewById(R.id.sendButton);
        Button clearButton = findViewById(R.id.clearButton);

        String savedDraft = draftStore.loadDraft();
        messageInput.setText(savedDraft);
        updateStatus(savedDraft);

        saveDraftButton.setOnClickListener(v -> saveDraft());
        sendButton.setOnClickListener(v -> sendMessage());
        clearButton.setOnClickListener(v -> clearDraft());
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraftSilently();
    }

    private void saveDraft() {
        String message = messageInput.getText().toString();
        draftStore.saveDraft(message);
        updateStatus(message);
        Toast.makeText(this, R.string.draft_saved, Toast.LENGTH_SHORT).show();
    }

    private void saveDraftSilently() {
        String message = messageInput.getText().toString();
        draftStore.saveDraft(message);
        updateStatus(message);
    }

    private void sendMessage() {
        String message = messageInput.getText().toString().trim();
        if (TextUtils.isEmpty(message)) {
            Toast.makeText(this, R.string.empty_message_error, Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, getString(R.string.message_sent, message), Toast.LENGTH_LONG).show();
        draftStore.clearDraft();
        messageInput.setText("");
        updateStatus("");
    }

    private void clearDraft() {
        draftStore.clearDraft();
        messageInput.setText("");
        updateStatus("");
        Toast.makeText(this, R.string.draft_cleared, Toast.LENGTH_SHORT).show();
    }

    private void updateStatus(String message) {
        if (TextUtils.isEmpty(message)) {
            statusText.setText(R.string.no_draft);
        } else {
            statusText.setText(R.string.draft_available);
        }
    }
}
