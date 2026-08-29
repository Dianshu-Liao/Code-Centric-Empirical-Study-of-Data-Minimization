package com.example;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DraftEditorActivity extends AppCompatActivity {

    public static final String EXTRA_DRAFT_ID = "extra_draft_id";

    private EditText etRecipient;
    private EditText etSubject;
    private EditText etBody;
    private Spinner spinnerCategory;
    private TextView tvStatus;
    private Button btnSave;
    private Button btnSend;
    private Button btnDelete;

    private DatabaseHelper dbHelper;
    private long currentDraftId = -1;
    private boolean isSending = false;

    private Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSaveRunnable = this::saveDraftLocally;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DatabaseHelper(this);

        if (getIntent() != null && getIntent().hasExtra(EXTRA_DRAFT_ID)) {
            currentDraftId = getIntent().getLongExtra(EXTRA_DRAFT_ID, -1);
        }

        setupUI();
        loadExistingDraft();
        setupTextWatchers();
    }

    private void setupUI() {
        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(Color.parseColor("#F8F9FA"));
        int padding = dpToPx(16);
        mainLayout.setPadding(padding, padding, padding, padding);

        // Status bar header
        tvStatus = new TextView(this);
        tvStatus.setText("Draft auto-save enabled");
        tvStatus.setTextSize(12);
        tvStatus.setTextColor(Color.parseColor("#49454F"));
        tvStatus.setGravity(Gravity.END);
        tvStatus.setPadding(0, 0, 0, dpToPx(8));
        mainLayout.addView(tvStatus);

        // Recipient field
        TextView tvRecipientLabel = new TextView(this);
        tvRecipientLabel.setText("To:");
        tvRecipientLabel.setTextSize(14);
        tvRecipientLabel.setTypeface(null, Typeface.BOLD);
        tvRecipientLabel.setTextColor(Color.parseColor("#1C1B1F"));
        mainLayout.addView(tvRecipientLabel);

        etRecipient = new EditText(this);
        etRecipient.setHint("Recipient email or phone number");
        etRecipient.setTextSize(15);
        etRecipient.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        etRecipient.setBackgroundColor(Color.WHITE);
        mainLayout.addView(etRecipient);

        // Category Spinner
        TextView tvCategoryLabel = new TextView(this);
        tvCategoryLabel.setText("Category:");
        tvCategoryLabel.setTextSize(14);
        tvCategoryLabel.setTypeface(null, Typeface.BOLD);
        tvCategoryLabel.setTextColor(Color.parseColor("#1C1B1F"));
        tvCategoryLabel.setPadding(0, dpToPx(12), 0, dpToPx(4));
        mainLayout.addView(tvCategoryLabel);

        spinnerCategory = new Spinner(this);
        String[] categories = new String[]{"General", "Work", "Personal", "Important", "Idea"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(categoryAdapter);
        spinnerCategory.setBackgroundColor(Color.WHITE);
        mainLayout.addView(spinnerCategory);

        // Subject field
        TextView tvSubjectLabel = new TextView(this);
        tvSubjectLabel.setText("Subject:");
        tvSubjectLabel.setTextSize(14);
        tvSubjectLabel.setTypeface(null, Typeface.BOLD);
        tvSubjectLabel.setTextColor(Color.parseColor("#1C1B1F"));
        tvSubjectLabel.setPadding(0, dpToPx(12), 0, dpToPx(4));
        mainLayout.addView(tvSubjectLabel);

        etSubject = new EditText(this);
        etSubject.setHint("Subject line");
        etSubject.setTextSize(15);
        etSubject.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        etSubject.setBackgroundColor(Color.WHITE);
        mainLayout.addView(etSubject);

        // Message Body field
        TextView tvBodyLabel = new TextView(this);
        tvBodyLabel.setText("Message:");
        tvBodyLabel.setTextSize(14);
        tvBodyLabel.setTypeface(null, Typeface.BOLD);
        tvBodyLabel.setTextColor(Color.parseColor("#1C1B1F"));
        tvBodyLabel.setPadding(0, dpToPx(12), 0, dpToPx(4));
        mainLayout.addView(tvBodyLabel);

        etBody = new EditText(this);
        etBody.setHint("Type your message draft here...");
        etBody.setTextSize(15);
        etBody.setGravity(Gravity.TOP | Gravity.START);
        etBody.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        etBody.setBackgroundColor(Color.WHITE);
        etBody.setMinLines(8);

        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        etBody.setLayoutParams(bodyParams);
        mainLayout.addView(etBody);

        // Bottom Action buttons layout
        LinearLayout buttonContainer = new LinearLayout(this);
        buttonContainer.setOrientation(LinearLayout.HORIZONTAL);
        buttonContainer.setPadding(0, dpToPx(12), 0, 0);

        btnDelete = new Button(this, null, android.R.attr.borderlessButtonStyle);
        btnDelete.setText("Discard");
        btnDelete.setTextColor(Color.parseColor("#B3261E"));
        btnDelete.setOnClickListener(v -> discardDraft());

        btnSave = new Button(this);
        btnSave.setText("Save Draft");
        btnSave.setBackgroundColor(Color.parseColor("#4A6572"));
        btnSave.setTextColor(Color.WHITE);
        btnSave.setOnClickListener(v -> {
            saveDraftLocally();
            Toast.makeText(this, "Draft saved!", Toast.LENGTH_SHORT).show();
            finish();
        });

        btnSend = new Button(this);
        btnSend.setText("Send");
        btnSend.setBackgroundColor(Color.parseColor("#6750A4"));
        btnSend.setTextColor(Color.WHITE);
        btnSend.setOnClickListener(v -> sendMessage());

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        btnParams.setMargins(dpToPx(4), 0, dpToPx(4), 0);
        btnDelete.setLayoutParams(btnParams);
        btnSave.setLayoutParams(btnParams);
        btnSend.setLayoutParams(btnParams);

        buttonContainer.addView(btnDelete);
        buttonContainer.addView(btnSave);
        buttonContainer.addView(btnSend);

        mainLayout.addView(buttonContainer);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.addView(mainLayout);

        setContentView(scrollView);
    }

    private void loadExistingDraft() {
        if (currentDraftId != -1) {
            DraftMessage draft = dbHelper.getDraft(currentDraftId);
            if (draft != null) {
                etRecipient.setText(draft.getRecipient());
                etSubject.setText(draft.getSubject());
                etBody.setText(draft.getBody());
                tvStatus.setText("Loaded saved draft");
            }
        }
    }

    private void setupTextWatchers() {
        TextWatcher autoSaveWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvStatus.setText("Saving...");
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
                autoSaveHandler.postDelayed(autoSaveRunnable, 1000);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        etRecipient.addTextChangedListener(autoSaveWatcher);
        etSubject.addTextChangedListener(autoSaveWatcher);
        etBody.addTextChangedListener(autoSaveWatcher);
    }

    private void saveDraftLocally() {
        if (isSending) return;

        String recipient = etRecipient.getText().toString().trim();
        String subject = etSubject.getText().toString().trim();
        String body = etBody.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem() != null ?
                spinnerCategory.getSelectedItem().toString() : "General";

        DraftMessage draft = new DraftMessage(currentDraftId, recipient, subject, body, System.currentTimeMillis(), category);

        if (draft.isEmpty()) {
            if (currentDraftId != -1) {
                dbHelper.deleteDraft(currentDraftId);
                currentDraftId = -1;
            }
            tvStatus.setText("Empty draft (not saved)");
            return;
        }

        if (currentDraftId == -1) {
            long newId = dbHelper.insertDraft(draft);
            if (newId != -1) {
                currentDraftId = newId;
                tvStatus.setText("Saved locally (" + new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()) + ")");
            }
        } else {
            dbHelper.updateDraft(draft);
            tvStatus.setText("Saved locally (" + new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()) + ")");
        }
    }

    private void sendMessage() {
        String recipient = etRecipient.getText().toString().trim();
        String body = etBody.getText().toString().trim();

        if (recipient.isEmpty()) {
            Toast.makeText(this, "Please enter a recipient before sending", Toast.LENGTH_SHORT).show();
            return;
        }

        if (body.isEmpty()) {
            Toast.makeText(this, "Cannot send an empty message", Toast.LENGTH_SHORT).show();
            return;
        }

        isSending = true;

        // Delete draft from local DB since user decides to send it
        if (currentDraftId != -1) {
            dbHelper.deleteDraft(currentDraftId);
        }

        Toast.makeText(this, "Message sent to " + recipient + "!", Toast.LENGTH_LONG).show();
        finish();
    }

    private void discardDraft() {
        if (currentDraftId != -1) {
            dbHelper.deleteDraft(currentDraftId);
        }
        Toast.makeText(this, "Draft discarded", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraftLocally();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
