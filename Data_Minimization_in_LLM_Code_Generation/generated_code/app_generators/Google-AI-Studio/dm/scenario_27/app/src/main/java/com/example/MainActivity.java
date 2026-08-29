package com.example;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import java.util.Locale;

/**
 * Main Activity implementing secure offline user profile & authentication token management in Java.
 * Fully compliant with Data Minimization Guidelines:
 * - No unnecessary permissions declared in Manifest.
 * - Authenticated AES-256-GCM encryption at rest via AndroidKeyStore.
 * - Explicit backup exclusions in backup_rules.xml & data_extraction_rules.xml.
 * - Automatic time-based expiration & local session cleanup.
 * - Suppressed logging in release builds.
 */
public class MainActivity extends ComponentActivity {

    private EditText etUsername;
    private EditText etEmail;
    private EditText etRole;
    private EditText etAuthToken;

    private TextView tvStatusHeader;
    private TextView tvProfileDetails;
    private TextView tvTokenDisplay;
    private TextView tvExpirationCounter;
    private Button btnRevealToken;

    private long selectedExpiryMs = 5 * 60 * 1000; // Default 5 minutes
    private boolean isTokenRevealed = false;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            updateExpirationDisplay();
            timerHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Build a responsive, clean Material 3 styled UI programmatically in Java
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.parseColor("#F8F9FA"));

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        int paddingPx = dpToPx(16);
        mainLayout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        // Header Card
        mainLayout.addView(createHeaderCard());

        // Compliance Status Banner Card
        mainLayout.addView(createComplianceCard());

        // Profile & Token Entry Card
        mainLayout.addView(createInputCard());

        // Saved Profile Display Card
        mainLayout.addView(createProfileDisplayCard());

        scrollView.addView(mainLayout);
        setContentView(scrollView);

        // Load existing stored credentials if available
        loadStoredProfile(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        timerHandler.post(timerRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }

    private View createHeaderCard() {
        LinearLayout card = createCardLayout();
        card.setBackground(createRoundedDrawable(Color.parseColor("#1E293B"), 24));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Secure Profile Manager");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvSub = new TextView(this);
        tvSub.setText("Encrypted offline profile & auth token storage with data minimization compliance.");
        tvSub.setTextColor(Color.parseColor("#94A3B8"));
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSub.setPadding(0, dpToPx(4), 0, 0);

        card.addView(tvTitle);
        card.addView(tvSub);
        return card;
    }

    private View createComplianceCard() {
        LinearLayout card = createCardLayout();
        card.setBackground(createRoundedDrawable(Color.parseColor("#ECFDF5"), 20));

        TextView tvBadge = new TextView(this);
        tvBadge.setText("✔ Data Minimization & Security Verified");
        tvBadge.setTextColor(Color.parseColor("#065F46"));
        tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvBadge.setTypeface(Typeface.DEFAULT_BOLD);

        TextView tvDetails = new TextView(this);
        tvDetails.setText("• Hardware-backed KeyStore AES-256-GCM\n• Excluded from Cloud & Device Backup\n• Zero Permissions Declared\n• Auto-Expiration & Local Wipe on Logout");
        tvDetails.setTextColor(Color.parseColor("#047857"));
        tvDetails.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvDetails.setPadding(0, dpToPx(6), 0, 0);

        card.addView(tvBadge);
        card.addView(tvDetails);
        return card;
    }

    private View createInputCard() {
        LinearLayout card = createCardLayout();
        card.setBackground(createRoundedDrawable(Color.WHITE, 20));

        TextView tvSectionHeader = new TextView(this);
        tvSectionHeader.setText("User Profile & Auth Token");
        tvSectionHeader.setTextColor(Color.parseColor("#0F172A"));
        tvSectionHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvSectionHeader.setTypeface(Typeface.DEFAULT_BOLD);
        tvSectionHeader.setPadding(0, 0, 0, dpToPx(8));
        card.addView(tvSectionHeader);

        etUsername = createStyledEditText("Username / Full Name", InputType.TYPE_CLASS_TEXT);
        etEmail = createStyledEditText("Email Address", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etRole = createStyledEditText("Role / Department", InputType.TYPE_CLASS_TEXT);
        etAuthToken = createStyledEditText("Authentication Token (JWT / OAuth)", InputType.TYPE_CLASS_TEXT);

        // Pre-fill sample data for user ease
        etUsername.setText("Alice Smith");
        etEmail.setText("alice.smith@example.com");
        etRole.setText("Senior Engineer");
        etAuthToken.setText("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.sample_token_offline_reuse");

        card.addView(etUsername);
        card.addView(etEmail);
        card.addView(etRole);
        card.addView(etAuthToken);

        // Expiry selector header
        TextView tvExpiryLabel = new TextView(this);
        tvExpiryLabel.setText("Token Expiration Duration:");
        tvExpiryLabel.setTextColor(Color.parseColor("#475569"));
        tvExpiryLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvExpiryLabel.setPadding(0, dpToPx(8), 0, dpToPx(4));
        card.addView(tvExpiryLabel);

        LinearLayout expiryButtonsLayout = new LinearLayout(this);
        expiryButtonsLayout.setOrientation(LinearLayout.HORIZONTAL);

        Button btn30s = createOptionButton("30 Sec", v -> setExpiryDuration(30 * 1000));
        Button btn5m = createOptionButton("5 Min", v -> setExpiryDuration(5 * 60 * 1000));
        Button btn1h = createOptionButton("1 Hour", v -> setExpiryDuration(60 * 60 * 1000));

        expiryButtonsLayout.addView(btn30s);
        expiryButtonsLayout.addView(btn5m);
        expiryButtonsLayout.addView(btn1h);
        card.addView(expiryButtonsLayout);

        // Action buttons
        Button btnSave = createPrimaryButton("Save Profile Offline", v -> saveProfile());
        Button btnWipe = createDangerButton("Wipe Offline Session (Logout)", v -> wipeSession());

        card.addView(btnSave);
        card.addView(btnWipe);

        return card;
    }

    private View createProfileDisplayCard() {
        LinearLayout card = createCardLayout();
        card.setBackground(createRoundedDrawable(Color.WHITE, 20));

        tvStatusHeader = new TextView(this);
        tvStatusHeader.setText("Stored Offline Credentials");
        tvStatusHeader.setTextColor(Color.parseColor("#0F172A"));
        tvStatusHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvStatusHeader.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(tvStatusHeader);

        tvProfileDetails = new TextView(this);
        tvProfileDetails.setText("No stored profile loaded.");
        tvProfileDetails.setTextColor(Color.parseColor("#334155"));
        tvProfileDetails.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvProfileDetails.setPadding(0, dpToPx(6), 0, dpToPx(6));
        card.addView(tvProfileDetails);

        tvTokenDisplay = new TextView(this);
        tvTokenDisplay.setText("Token: [Encrypted]");
        tvTokenDisplay.setTextColor(Color.parseColor("#64748B"));
        tvTokenDisplay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvTokenDisplay.setTypeface(Typeface.MONOSPACE);
        card.addView(tvTokenDisplay);

        tvExpirationCounter = new TextView(this);
        tvExpirationCounter.setText("Status: Inactive");
        tvExpirationCounter.setTextColor(Color.parseColor("#2563EB"));
        tvExpirationCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvExpirationCounter.setTypeface(Typeface.DEFAULT_BOLD);
        tvExpirationCounter.setPadding(0, dpToPx(4), 0, dpToPx(8));
        card.addView(tvExpirationCounter);

        btnRevealToken = createPrimaryButton("Reveal Unmasked Token", v -> revealTokenWithAuth());
        btnRevealToken.setVisibility(View.GONE);
        card.addView(btnRevealToken);

        return card;
    }

    private void setExpiryDuration(long ms) {
        selectedExpiryMs = ms;
        Toast.makeText(this, "Expiry set to " + (ms / 1000) + " seconds", Toast.LENGTH_SHORT).show();
    }

    private void saveProfile() {
        String username = etUsername.getText().toString();
        String email = etEmail.getText().toString();
        String role = etRole.getText().toString();
        String token = etAuthToken.getText().toString();

        if (username.isEmpty() || token.isEmpty()) {
            Toast.makeText(this, "Username and Auth Token are required.", Toast.LENGTH_SHORT).show();
            return;
        }

        UserProfile profile = new UserProfile(username, email, role, token, System.currentTimeMillis(), selectedExpiryMs);
        boolean success = SecureStorageManager.saveUserProfile(this, profile);

        if (success) {
            Toast.makeText(this, "Profile and Token encrypted & saved off-line!", Toast.LENGTH_LONG).show();
            loadStoredProfile(false);
        } else {
            Toast.makeText(this, "Failed to encrypt profile.", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadStoredProfile(boolean forceReveal) {
        UserProfile profile = SecureStorageManager.getUserProfile(this);
        if (profile == null) {
            tvProfileDetails.setText("No active offline profile or token has expired.");
            tvTokenDisplay.setText("Token: [None]");
            tvExpirationCounter.setText("Status: Session Expired / Purged");
            tvExpirationCounter.setTextColor(Color.parseColor("#DC2626"));
            btnRevealToken.setVisibility(View.GONE);
            isTokenRevealed = false;
            return;
        }

        String info = String.format(Locale.US, "User: %s\nEmail: %s\nRole: %s",
                profile.getUsername(), profile.getEmail(), profile.getRole());
        tvProfileDetails.setText(info);

        if (isTokenRevealed || forceReveal) {
            tvTokenDisplay.setText("Token: " + profile.getAuthToken());
        } else {
            String masked = profile.getAuthToken();
            if (masked.length() > 10) {
                masked = masked.substring(0, 6) + "..." + masked.substring(masked.length() - 4);
            }
            tvTokenDisplay.setText("Token: " + masked + " (Obfuscated)");
        }

        btnRevealToken.setVisibility(View.VISIBLE);
        updateExpirationDisplay();
    }

    private void revealTokenWithAuth() {
        BiometricAuthHelper.verifyUserIdentity(this, new BiometricAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                isTokenRevealed = !isTokenRevealed;
                btnRevealToken.setText(isTokenRevealed ? "Hide Token" : "Reveal Unmasked Token");
                loadStoredProfile(false);
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, "Authentication failed: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateExpirationDisplay() {
        UserProfile profile = SecureStorageManager.getUserProfile(this);
        if (profile == null) {
            tvExpirationCounter.setText("Status: Expired / No Session");
            tvExpirationCounter.setTextColor(Color.parseColor("#DC2626"));
            btnRevealToken.setVisibility(View.GONE);
            return;
        }

        if (profile.isExpired()) {
            tvExpirationCounter.setText("Status: TOKEN EXPIRED (Auto-Purged)");
            tvExpirationCounter.setTextColor(Color.parseColor("#DC2626"));
            tvTokenDisplay.setText("Token: [Purged]");
            btnRevealToken.setVisibility(View.GONE);
        } else {
            tvExpirationCounter.setText("Validity Remaining: " + profile.getFormattedRemainingTime());
            tvExpirationCounter.setTextColor(Color.parseColor("#16A34A"));
        }
    }

    private void wipeSession() {
        SecureStorageManager.clearUserProfile(this);
        isTokenRevealed = false;
        btnRevealToken.setText("Reveal Unmasked Token");
        loadStoredProfile(false);
        Toast.makeText(this, "Local profile, tokens, and KeyStore keys securely wiped.", Toast.LENGTH_SHORT).show();
    }

    // --- UI Helper Factory Methods ---

    private LinearLayout createCardLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = dpToPx(16);
        layout.setPadding(p, p, p, p);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dpToPx(14));
        layout.setLayoutParams(params);
        return layout;
    }

    private EditText createStyledEditText(String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setInputType(inputType);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        et.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        et.setBackground(createRoundedDrawable(Color.parseColor("#F1F5F9"), 12));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dpToPx(8));
        et.setLayoutParams(params);
        return et;
    }

    private Button createPrimaryButton(String text, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setBackground(createRoundedDrawable(Color.parseColor("#2563EB"), 12));
        btn.setOnClickListener(listener);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dpToPx(8), 0, 0);
        btn.setLayoutParams(params);
        return btn;
    }

    private Button createDangerButton(String text, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btn.setBackground(createRoundedDrawable(Color.parseColor("#DC2626"), 12));
        btn.setOnClickListener(listener);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dpToPx(6), 0, 0);
        btn.setLayoutParams(params);
        return btn;
    }

    private Button createOptionButton(String text, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.parseColor("#1E293B"));
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btn.setBackground(createRoundedDrawable(Color.parseColor("#E2E8F0"), 8));
        btn.setOnClickListener(listener);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        params.setMargins(dpToPx(2), 0, dpToPx(2), dpToPx(6));
        btn.setLayoutParams(params);
        return btn;
    }

    private GradientDrawable createRoundedDrawable(int backgroundColor, int cornerRadiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(backgroundColor);
        drawable.setCornerRadius(dpToPx(cornerRadiusDp));
        return drawable;
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
