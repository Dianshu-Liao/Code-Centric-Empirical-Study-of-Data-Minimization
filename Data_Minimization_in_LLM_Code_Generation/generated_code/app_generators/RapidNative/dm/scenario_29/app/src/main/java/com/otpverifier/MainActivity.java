package com.otpverifier;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.otpverifier.data.OTPDatabaseHelper;
import com.otpverifier.data.OTPVerificationManager;
import com.otpverifier.data.OTPVerificationManager.OTPEntry;
import com.otpverifier.util.SecurityUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Single-activity app for temporary verification-code storage.
 *
 * No permission requests on launch – all actions are user-initiated
 * (manual code entry, tap-to-copy, purge-expired).
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private OTPVerificationManager otpManager;

    private TextInputEditText codeInput;
    private TextInputEditText senderInput;
    private Button            addButton;
    private Button            purgeButton;
    private Button            clearAllButton;
    private RecyclerView      recyclerView;
    private OTPAdapter        adapter;
    private TextView          emptyView;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Periodic list refresh while the activity is visible.
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshList();
            mainHandler.postDelayed(this, 10_000L); // every 10 s
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // One-time key generation – scoped to this app's purpose.
        SecurityUtils.generateKey();

        otpManager = new OTPVerificationManager(this);

        bindViews();
        setupRecyclerView();
        setupListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        otpManager.startPeriodicPurge();
        refreshList();
        mainHandler.postDelayed(refreshRunnable, 10_000L);
    }

    @Override
    protected void onStop() {
        super.onStop();
        mainHandler.removeCallbacks(refreshRunnable);
        otpManager.stopPeriodicPurge();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Cancel any stale authentication / crypto sessions implicitly.
    }

    // ---- View wiring --------------------------------------------------------

    private void bindViews() {
        codeInput   = findViewById(R.id.et_code);
        senderInput = findViewById(R.id.et_sender);
        addButton   = findViewById(R.id.btn_add);
        purgeButton = findViewById(R.id.btn_purge);
        clearAllButton = findViewById(R.id.btn_clear_all);
        recyclerView   = findViewById(R.id.rv_codes);
        emptyView      = findViewById(R.id.tv_empty);
    }

    private void setupRecyclerView() {
        adapter = new OTPAdapter(this::onCodeClicked, this::onCodeLongPressed);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        // Add code – user-initiated only.
        addButton.setOnClickListener(v -> onAddCode());

        // Allow IME action "Done" on the code field.
        codeInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                onAddCode();
                return true;
            }
            return false;
        });

        purgeButton.setOnClickListener(v -> {
            int deleted = otpManager.expireNow();
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Manual purge: " + deleted + " row(s)");
            }
            refreshList();
            Toast.makeText(this,
                    getString(R.string.purged_count, deleted),
                    Toast.LENGTH_SHORT).show();
        });

        clearAllButton.setOnClickListener(v -> {
            otpManager.deleteAll();
            SecurityUtils.deleteKey();
            SecurityUtils.generateKey();
            refreshList();
            Toast.makeText(this, R.string.all_cleared, Toast.LENGTH_SHORT).show();
        });
    }

    // ---- Business -----------------------------------------------------------

    private void onAddCode() {
        String code = codeInput.getText().toString().trim();
        if (TextUtils.isEmpty(code)) {
            codeInput.setError(getString(R.string.error_empty_code));
            return;
        }
        codeInput.setError(null);

        String sender = senderInput.getText().toString().trim();
        if (TextUtils.isEmpty(sender)) {
            sender = getString(R.string.unknown_sender);
        }

        otpManager.storeCode(code, sender);

        // Clear inputs (user feedback).
        codeInput.setText("");
        senderInput.setText("");
        codeInput.requestFocus();

        refreshList();
    }

    private void onCodeClicked(@NonNull OTPVerificationManager.OTPEntry entry) {
        // Copy code to clipboard – user-initiated tap.
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        android.content.ClipData clip =
                android.content.ClipData.newPlainText("verification_code", entry.code);
        clipboard.setPrimaryClip(clip);

        // Mark consumed so it is visually distinguished and not re-copied accidentally.
        otpManager.markUsed(entry.id);
        refreshList();

        Toast.makeText(this, R.string.code_copied, Toast.LENGTH_SHORT).show();
    }

    private void onCodeLongPressed(@NonNull OTPVerificationManager.OTPEntry entry) {
        // Long-press deletes a single entry (explicit user action).
        otpManager.markUsed(entry.id);
        otpManager.expireNow(); // immediately clean
        refreshList();
    }

    private void refreshList() {
        List<OTPVerificationManager.OTPEntry> codes = otpManager.getActiveCodes();
        adapter.submitList(codes);

        if (codes.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    // ---- Adapter ------------------------------------------------------------

    static class OTPAdapter extends RecyclerView.Adapter<OTPAdapter.ViewHolder> {

        private final OnItemClickListener     clickListener;
        private final OnItemLongClickListener longClickListener;
        private List<OTPVerificationManager.OTPEntry> items = java.util.Collections.emptyList();

        interface OnItemClickListener {
            void onItemClick(@NonNull OTPVerificationManager.OTPEntry entry);
        }
        interface OnItemLongClickListener {
            void onItemLongClick(@NonNull OTPVerificationManager.OTPEntry entry);
        }

        OTPAdapter(OnItemClickListener click, OnItemLongClickListener longClick) {
            this.clickListener     = click;
            this.longClickListener = longClick;
        }

        void submitList(@NonNull List<OTPVerificationManager.OTPEntry> list) {
            this.items = list;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            android.view.LayoutInflater inflater = android.view.LayoutInflater.from(parent.getContext());
            View v = inflater.inflate(R.layout.item_otp_code, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            OTPVerificationManager.OTPEntry entry = items.get(position);
            holder.bind(entry);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvCode;
            final TextView tvSender;
            final TextView tvExpiry;
            final View     usedStripe;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvCode      = itemView.findViewById(R.id.tv_item_code);
                tvSender    = itemView.findViewById(R.id.tv_item_sender);
                tvExpiry    = itemView.findViewById(R.id.tv_item_expiry);
                usedStripe  = itemView.findViewById(R.id.v_used_stripe);

                itemView.setOnClickListener(v -> {
                    int pos = getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        clickListener.onItemClick(items.get(pos));
                    }
                });
                itemView.setOnLongClickListener(v -> {
                    int pos = getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        longClickListener.onItemLongClick(items.get(pos));
                    }
                    return true;
                });
            }

            void bind(@NonNull OTPVerificationManager.OTPEntry entry) {
                tvCode.setText(entry.code);
                tvSender.setText(entry.sender);

                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                tvExpiry.setText(getString(R.string.expires_at, sdf.format(new Date(entry.expiresAtMs))));

                usedStripe.setVisibility(entry.isUsed ? View.VISIBLE : View.GONE);
                itemView.setAlpha(entry.isUsed ? 0.5f : 1.0f);
            }
        }
    }
}
