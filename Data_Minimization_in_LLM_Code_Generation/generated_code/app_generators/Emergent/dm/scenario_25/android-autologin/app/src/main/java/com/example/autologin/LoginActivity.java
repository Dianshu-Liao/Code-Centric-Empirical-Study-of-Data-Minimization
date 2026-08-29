package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.example.autologin.model.Credentials;
import com.example.autologin.security.BiometricAuthHelper;
import com.example.autologin.security.CredentialCryptoManager;
import com.example.autologin.security.CredentialStore;
import com.example.autologin.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Manual login screen.
 *
 * <p>Credentials are only persisted when the user explicitly ticks
 * "Remember me for auto sign-in" — an opt-in, user-initiated action that then
 * triggers the biometric-bound key creation and encryption. Nothing is stored
 * silently.</p>
 */
public class LoginActivity extends FragmentActivity {

    private CredentialCryptoManager cryptoManager;
    private CredentialStore credentialStore;
    private BiometricAuthHelper biometricAuthHelper;

    private EditText usernameInput;
    private EditText passwordInput;
    private CheckBox rememberCheckbox;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        cryptoManager = new CredentialCryptoManager();
        credentialStore = new CredentialStore(this, cryptoManager);
        biometricAuthHelper = new BiometricAuthHelper(this);

        usernameInput = findViewById(R.id.username_input);
        passwordInput = findViewById(R.id.password_input);
        rememberCheckbox = findViewById(R.id.remember_checkbox);
        statusView = findViewById(R.id.login_status);

        Button loginButton = findViewById(R.id.login_button);
        loginButton.setOnClickListener(v -> onLoginClicked());
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricAuthHelper.cancel();
    }

    private void onLoginClicked() {
        String username = usernameInput.getText().toString().trim();
        char[] password = getPasswordChars();

        if (TextUtils.isEmpty(username) || password.length == 0) {
            statusView.setText(R.string.enter_credentials);
            return;
        }

        // A real app would validate against a backend here and obtain a
        // short-lived, task-scoped token. This local sample treats any
        // non-empty pair as a successful sign-in.
        Credentials credentials = new Credentials(username, password);

        if (rememberCheckbox.isChecked()) {
            persistWithBiometrics(credentials);
        } else {
            credentials.wipe();
            goToHome(username);
        }
    }

    private char[] getPasswordChars() {
        int length = passwordInput.length();
        char[] out = new char[length];
        passwordInput.getText().getChars(0, length, out, 0);
        return out;
    }

    private void persistWithBiometrics(Credentials credentials) {
        if (!BiometricAuthHelper.canAuthenticate(this)) {
            // Cannot securely store without biometrics; proceed without saving.
            statusView.setText(R.string.biometric_unavailable);
            String username = credentials.getUsername();
            credentials.wipe();
            goToHome(username);
            return;
        }
        try {
            // (Re)create the biometric-bound key, then unlock it to encrypt.
            cryptoManager.deleteKey();
            cryptoManager.createKey();
            Cipher cipher = cryptoManager.getEncryptCipher();

            biometricAuthHelper.authenticate(
                    getString(R.string.biometric_enable_title),
                    getString(R.string.biometric_enable_subtitle),
                    cipher,
                    new BiometricAuthHelper.Callback() {
                        @Override
                        public void onSuccess(@NonNull Cipher unlocked) {
                            saveAndProceed(credentials, unlocked);
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            handleSaveFailure(credentials);
                        }

                        @Override
                        public void onCancelled() {
                            handleSaveFailure(credentials);
                        }
                    });
        } catch (Exception e) {
            SecureLog.e("Enabling auto sign-in failed", e);
            handleSaveFailure(credentials);
        }
    }

    private void saveAndProceed(Credentials credentials, Cipher unlockedCipher) {
        try {
            credentialStore.save(credentials, unlockedCipher);
            String username = credentials.getUsername();
            credentials.wipe();
            runOnUiThread(() -> goToHome(username));
        } catch (Exception e) {
            SecureLog.e("Credential save failed", e);
            handleSaveFailure(credentials);
        }
    }

    private void handleSaveFailure(Credentials credentials) {
        // Do not persist anything on failure; continue as a normal sign-in.
        credentialStore.clear();
        String username = credentials.getUsername();
        credentials.wipe();
        runOnUiThread(() -> goToHome(username));
    }

    private void goToHome(String username) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USERNAME, username);
        startActivity(intent);
        finish();
    }
}
