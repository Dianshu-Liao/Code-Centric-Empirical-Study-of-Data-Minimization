package com.example.draftsaver;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText messageEditText;
    private Button saveDraftButton;
    private Button sendButton;
    private ListView draftsListView;

    private List<String> draftsList;
    private ArrayAdapter<String> draftsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize views
        messageEditText = findViewById(R.id.messageEditText);
        saveDraftButton = findViewById(R.id.saveDraftButton);
        sendButton = findViewById(R.id.sendButton);
        draftsListView = findViewById(R.id.draftsListView);

        // Initialize draft list and adapter
        draftsList = new ArrayList<>();
        draftsAdapter = new ArrayAdapter<>(this, R.layout.list_item_draft, R.id.draftTextView, draftsList);
        draftsListView.setAdapter(draftsAdapter);

        // Load existing drafts
        loadDrafts();

        // Set up button listeners
        saveDraftButton.setOnClickListener(v -> saveCurrentDraft());
        sendButton.setOnClickListener(v -> sendMessage());

        // Set up list view item click listener to load a draft for editing
        draftsListView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedDraft = draftsList.get(position);
            messageEditText.setText(selectedDraft);
            messageEditText.setSelection(selectedDraft.length()); // Move cursor to the end

            // Remove the draft from the list as it's now being edited
            draftsList.remove(position);
            draftsAdapter.notifyDataSetChanged();
            DraftManager.saveDrafts(this, draftsList);

            Toast.makeText(this, R.string.toast_draft_loaded, Toast.LENGTH_SHORT).show();
        });
    }

    private void loadDrafts() {
        List<String> loadedDrafts = DraftManager.loadDrafts(this);
        draftsList.clear();
        draftsList.addAll(loadedDrafts);
        draftsAdapter.notifyDataSetChanged();
    }

    private void saveCurrentDraft() {
        String message = messageEditText.getText().toString().trim();
        if (message.isEmpty()) {
            Toast.makeText(this, R.string.toast_draft_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        draftsList.add(0, message); // Add to the top of the list
        draftsAdapter.notifyDataSetChanged();
        DraftManager.saveDrafts(this, draftsList);

        messageEditText.setText("");
        Toast.makeText(this, R.string.toast_draft_saved, Toast.LENGTH_SHORT).show();
    }

    private void sendMessage() {
        String message = messageEditText.getText().toString().trim();
        if (message.isEmpty()) {
            Toast.makeText(this, R.string.toast_message_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        // In a real app, this is where you would send the message
        // For this example, we just show a toast and clear the text
        Toast.makeText(this, R.string.toast_message_sent, Toast.LENGTH_LONG).show();
        messageEditText.setText("");
    }
}
