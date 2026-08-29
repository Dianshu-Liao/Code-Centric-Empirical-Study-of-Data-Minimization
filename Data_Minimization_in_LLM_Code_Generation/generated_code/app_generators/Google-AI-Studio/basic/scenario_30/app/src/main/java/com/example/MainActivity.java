package com.example;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements DraftAdapter.OnDraftActionListener {

    private RecyclerView recyclerView;
    private DraftAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<DraftMessage> draftList = new ArrayList<>();
    private TextView tvEmptyState;
    private TextView tvDraftCount;
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new DatabaseHelper(this);

        setupUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDrafts();
    }

    private void setupUI() {
        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(Color.parseColor("#F5F5F5"));

        // Header Section
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#6750A4"));
        int headerPadding = dpToPx(16);
        header.setPadding(headerPadding, dpToPx(24), headerPadding, headerPadding);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Message Drafts");
        tvTitle.setTextSize(22);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(Color.WHITE);

        tvDraftCount = new TextView(this);
        tvDraftCount.setText("0 local drafts saved");
        tvDraftCount.setTextSize(14);
        tvDraftCount.setTextColor(Color.parseColor("#EADDFF"));
        tvDraftCount.setPadding(0, dpToPx(4), 0, dpToPx(8));

        // Search Bar inside Header
        etSearch = new EditText(this);
        etSearch.setHint("Search drafts by recipient, subject or text...");
        etSearch.setHintTextColor(Color.parseColor("#C4C4C4"));
        etSearch.setTextSize(14);
        etSearch.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));
        etSearch.setBackgroundColor(Color.WHITE);
        etSearch.setTextColor(Color.BLACK);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterDrafts(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        header.addView(tvTitle);
        header.addView(tvDraftCount);
        header.addView(etSearch);
        mainLayout.addView(header);

        // Action Row (Create Draft Button)
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(headerPadding, dpToPx(12), headerPadding, dpToPx(4));

        Button btnNewDraft = new Button(this);
        btnNewDraft.setText("+ Create New Draft");
        btnNewDraft.setBackgroundColor(Color.parseColor("#006A6A"));
        btnNewDraft.setTextColor(Color.WHITE);
        btnNewDraft.setTextSize(14);
        btnNewDraft.setOnClickListener(v -> openDraftEditor(-1));

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnNewDraft.setLayoutParams(btnParams);
        actionRow.addView(btnNewDraft);
        mainLayout.addView(actionRow);

        // Empty state View
        tvEmptyState = new TextView(this);
        tvEmptyState.setText("No saved drafts found.\nTap '+ Create New Draft' to compose and auto-save messages locally.");
        tvEmptyState.setTextSize(16);
        tvEmptyState.setTextColor(Color.parseColor("#747775"));
        tvEmptyState.setGravity(Gravity.CENTER);
        tvEmptyState.setPadding(dpToPx(24), dpToPx(48), dpToPx(24), dpToPx(48));
        tvEmptyState.setVisibility(View.GONE);
        mainLayout.addView(tvEmptyState);

        // RecyclerView for Drafts
        recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
        recyclerView.setClipToPadding(false);

        LinearLayout.LayoutParams rvParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        recyclerView.setLayoutParams(rvParams);

        adapter = new DraftAdapter(this, draftList, this);
        recyclerView.setAdapter(adapter);

        mainLayout.addView(recyclerView);

        setContentView(mainLayout);
    }

    private void loadDrafts() {
        draftList = dbHelper.getAllDrafts();
        adapter.updateData(draftList);
        updateHeaderAndEmptyState(draftList.size());
    }

    private void filterDrafts(String query) {
        if (query.isEmpty()) {
            draftList = dbHelper.getAllDrafts();
        } else {
            draftList = dbHelper.searchDrafts(query);
        }
        adapter.updateData(draftList);
        updateHeaderAndEmptyState(draftList.size());
    }

    private void updateHeaderAndEmptyState(int count) {
        tvDraftCount.setText(count + " local draft" + (count == 1 ? "" : "s") + " saved");
        if (count == 0) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void openDraftEditor(long draftId) {
        Intent intent = new Intent(this, DraftEditorActivity.class);
        if (draftId != -1) {
            intent.putExtra(DraftEditorActivity.EXTRA_DRAFT_ID, draftId);
        }
        startActivity(intent);
    }

    @Override
    public void onDraftClick(DraftMessage draft) {
        openDraftEditor(draft.getId());
    }

    @Override
    public void onDraftDelete(DraftMessage draft) {
        dbHelper.deleteDraft(draft.getId());
        Toast.makeText(this, "Draft deleted", Toast.LENGTH_SHORT).show();
        loadDrafts();
    }

    @Override
    public void onDraftSend(DraftMessage draft) {
        if (draft.getRecipient() == null || draft.getRecipient().trim().isEmpty()) {
            Toast.makeText(this, "Cannot send draft without a recipient. Tap to edit.", Toast.LENGTH_SHORT).show();
            return;
        }

        dbHelper.deleteDraft(draft.getId());
        Toast.makeText(this, "Message sent to " + draft.getRecipient() + "!", Toast.LENGTH_LONG).show();
        loadDrafts();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
