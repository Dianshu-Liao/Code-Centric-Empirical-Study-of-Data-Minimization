package com.example.securelogin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.example.securelogin.auth.AuthManager;
import com.example.securelogin.auth.AuthResult;
import com.example.securelogin.auth.BiometricAuthHelper;
import com.example.securelogin.crypto.PasswordHasher;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Email/password sign-in screen.
 *
 * All authentication actions are triggered exclusively by explicit user taps —
 * there is no "request-all-on-launch" behavior and no permission or biometric
 * request issued from lifecycle/launcher context.
 */
public class LoginActivity extends FragmentActivity {

    private AuthManager authManager;
    private BiometricAuthHelper biometricHelper;

    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextView errorView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authManager = new AuthManager(this);
        biometricHelper = new BiometricAuthHelper(this);

        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        errorView = findViewById(R.id.text_error);

        MaterialButton loginButton = findViewById(R.id.button_login);
        MaterialButton registerButton = findViewById(R.id.button_register);
        MaterialButton biometricButton = findViewById(R.id.button_biometric);

        loginButton.setOnClickListener(v -> onLoginTapped());
        registerButton.setOnClickListener(v -> onRegisterTapped());

        if (biometricHelper.canAuthenticate() && authManager.hasValidSession()) {
            biometricButton.setVisibility(View.VISIBLE);
            biometricButton.setOnClickListener(v -> onBiometricTapped());
        } else {
            biometricButton.setVisibility(View.GONE);
        }
    }

    private void onLoginTapped() {
        clearError();
        String email = textOf(emailInput);
        char[] password = charsOf(passwordInput);

        AuthResult result = authManager.login(email, password);
        // AuthManager wipes the password array internally.

        if (result == AuthResult.SUCCESS) {
            goHome();
        } else if (result == AuthResult.EMPTY_INPUT) {
            showError(getString(R.string.err_empty));
        } else {
            showError(getString(R.string.err_generic));
        }
    }

    private void onRegisterTapped() {
        clearError();
        String email = textOf(emailInput);
        char[] password = charsOf(passwordInput);

        AuthResult result = authManager.register(email, password);

        if (result == AuthResult.SUCCESS) {
            showError(getString(R.string.msg_registered));
        } else if (result == AuthResult.ACCOUNT_EXISTS) {
            showError(getString(R.string.msg_account_exists));
        } else if (result == AuthResult.EMPTY_INPUT) {
            showError(getString(R.string.err_empty));
        } else {
            showError(getString(R.string.err_generic));
        }
    }

    private void onBiometricTapped() {
        biometricHelper.authenticate(
                getString(R.string.biometric_title),
                getString(R.string.biometric_subtitle),
                getString(R.string.biometric_cancel),
                new BiometricAuthHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        if (authManager.hasValidSession()) {
                            goHome();
                        } else {
                            showError(getString(R.string.err_generic));
                        }
                    }

                    @Override
                    public void onFailure() {
                        showError(getString(R.string.err_generic));
                    }
                });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale auth state.
        biometricHelper.cancel();
    }

    private void goHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }

    private void showError(String message) {
        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void clearError() {
        errorView.setText("");
        errorView.setVisibility(View.GONE);
    }

    private static String textOf(TextInputEditText input) {
        CharSequence cs = input.getText();
        return cs == null ? "" : cs.toString();
    }

    /** Reads the password into a transient char[] rather than an interned String. */
    private static char[] charsOf(TextInputEditText input) {
        CharSequence cs = input.getText();
        if (TextUtils.isEmpty(cs)) {
            return new char[0];
        }
        char[] out = new char[cs.length()];
        for (int i = 0; i < cs.length(); i++) {
            out[i] = cs.charAt(i);
        }
        return out;
    }
}
