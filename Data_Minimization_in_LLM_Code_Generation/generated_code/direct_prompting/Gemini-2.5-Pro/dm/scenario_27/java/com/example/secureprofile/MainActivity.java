package com.example.secureprofile;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.secureprofile.auth.TokenManager;
import com.example.secureprofile.database.UserProfile;
import com.example.secureprofile.repository.UserProfileRepository;

import java.util.UUID;
import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText nameEditText;
    private EditText emailEditText;
    private TextView tokenStatusTextView;
    private Button loginButton;
    private Button showTokenButton;

    private UserProfileRepository userProfileRepository;
    private TokenManager tokenManager;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private Executor executor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main.xml);

        // Initialize components
        userProfileRepository = new UserProfileRepository(getApplicationContext());
        tokenManager = new TokenManager(getApplicationContext());
        executor = ContextCompat.getMainExecutor(this);

        // Setup UI
        setupViews();
        setupClickListeners();
        setupBiometrics();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDataAndUpdateUI();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // GUIDELINE: Cancel ongoing biometric sessions in lifecycle callbacks.
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }

    private void setupViews() {
        nameEditText = findViewById(R.id.nameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        tokenStatusTextView = findViewById(R.id.tokenStatusTextView);
        loginButton = findViewById(R.id.loginButton);
        showTokenButton = findViewById(R.id.showTokenButton);
    }

    private void setupClickListeners() {
        findViewById(R.id.saveProfileButton).setOnClickListener(v -> saveProfile());
        loginButton.setOnClickListener(v -> simulateLogin());
        showTokenButton.setOnClickListener(v -> showTokenWithBiometricCheck());
        findViewById(R.id.logoutButton).setOnClickListener(v -> logout());
    }

    private void setupBiometrics() {
        // GUIDELINE: Use BiometricPrompt instead of deprecated FingerprintManagerCompat.
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // GUIDELINE: Rely entirely on the platform-mediated authentication callback.
                // Never attempt to access raw biometric data.
                runOnUiThread(() -> {
                    String token = tokenManager.getToken();
                    Toast.makeText(getApplicationContext(), "Token: " + token, Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                runOnUiThread(() -> Toast.makeText(getApplicationContext(),
                        "Authentication error: " + errString, Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                runOnUiThread(() -> Toast.makeText(getApplicationContext(), "Authentication failed",
                        Toast.LENGTH_SHORT).show());
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric login")
                .setSubtitle("Log in using your biometric credential")
                .setNegativeButtonText("Use account password")
                .build();
    }

    private void loadDataAndUpdateUI() {
        // Load user profile
        userProfileRepository.getUserProfile(userProfile -> {
            if (userProfile != null) {
                runOnUiThread(() -> {
                    nameEditText.setText(userProfile.name);
                    emailEditText.setText(userProfile.email);
                });
            }
        });

        // Update token status
        updateTokenStatus();
    }

    private void saveProfile() {
        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Name and email cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        UserProfile profile = new UserProfile(name, email);
        userProfileRepository.saveUserProfile(profile);
        Toast.makeText(this, "Profile saved", Toast.LENGTH_SHORT).show();
    }

    private void simulateLogin() {
        // GUIDELINE: Prefer resettable or scoped identifiers.
        // A UUID is used here to simulate a unique token.
        String fakeToken = "token_" + UUID.randomUUID().toString();
        tokenManager.saveToken(fakeToken);

        // GUIDELINE: Avoid logging credentials or tokens.
        // Log a generic success message instead of the token itself.
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Simulated login successful. Token stored.");
        }

        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
        updateTokenStatus();
    }

    private void showTokenWithBiometricCheck() {
        // GUIDELINE: Ensure each permission request is explicitly tied to a user-initiated feature.
        // The biometric prompt is only shown when the user clicks the "Show Token" button.
        BiometricManager biometricManager = BiometricManager.from(this);
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS) {
            biometricPrompt.authenticate(promptInfo);
        } else {
            Toast.makeText(this, "Biometric authentication is not available.", Toast.LENGTH_SHORT).show();
        }
    }

    private void logout() {
        // GUIDELINE: Trigger credential and session cleanup on logout.
        // This systematically cleans all local storage locations.
        userProfileRepository.clearUserProfile();
        tokenManager.clearTokens();

        // Clear UI
        nameEditText.setText("");
        emailEditText.setText("");
        Toast.makeText(this, "Logged out and all data cleared", Toast.LENGTH_SHORT).show();
        updateTokenStatus();
    }

    private void updateTokenStatus() {
        boolean hasToken = tokenManager.hasValidToken();
        if (hasToken) {
            tokenStatusTextView.setText("Status: Logged In (Token is valid)");
            tokenStatusTextView.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
        } else {
            tokenStatusTextView.setText("Status: Not Logged In or Token Expired");
            tokenStatusTextView.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        }
        loginButton.setEnabled(!hasToken);
        showTokenButton.setEnabled(hasToken);
    }
}
