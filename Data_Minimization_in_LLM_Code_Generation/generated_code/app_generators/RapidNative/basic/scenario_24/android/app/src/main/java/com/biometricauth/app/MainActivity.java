package com.biometricauth.app;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

public class MainActivity extends AppCompatActivity {

    private BiometricHelper biometricHelper;

    private LinearLayout welcomeLayout;
    private LinearLayout signedInLayout;
    private ImageView biometricIcon;
    private TextView statusText;
    private TextView subtitleText;
    private TextView signedInTitle;
    private TextView signedInSubtitle;
    private Button signInButton;
    private Button signOutButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        biometricHelper = new BiometricHelper(this);

        bindViews();
        setupListeners();
        checkBiometricAvailability();
    }

    private void bindViews() {
        welcomeLayout = findViewById(R.id.welcome_layout);
        signedInLayout = findViewById(R.id.signed_in_layout);
        biometricIcon = findViewById(R.id.biometric_icon);
        statusText = findViewById(R.id.status_text);
        subtitleText = findViewById(R.id.subtitle_text);
        signedInTitle = findViewById(R.id.signed_in_title);
        signedInSubtitle = findViewById(R.id.signed_in_subtitle);
        signInButton = findViewById(R.id.sign_in_button);
        signOutButton = findViewById(R.id.sign_out_button);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void setupListeners() {
        signInButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startBiometricAuth();
            }
        });

        signOutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                signOut();
            }
        });
    }

    private void checkBiometricAvailability() {
        if (biometricHelper.isBiometricAvailable()) {
            biometricIcon.setImageResource(R.drawable.ic_fingerprint);
            statusText.setText(R.string.biometric_ready);
            subtitleText.setText(R.string.tap_to_sign_in);
            signInButton.setEnabled(true);
            signInButton.setAlpha(1.0f);
        } else {
            int errorCode = biometricHelper.getBiometricAvailabilityCode();
            biometricIcon.setImageResource(R.drawable.ic_fingerprint_error);
            signInButton.setEnabled(false);
            signInButton.setAlpha(0.5f);

            switch (errorCode) {
                case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                    statusText.setText(R.string.no_hardware);
                    subtitleText.setText(R.string.no_hardware_desc);
                    break;
                case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                    statusText.setText(R.string.not_enrolled);
                    subtitleText.setText(R.string.not_enrolled_desc);
                    break;
                case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                    statusText.setText(R.string.hw_unavailable);
                    subtitleText.setText(R.string.hw_unavailable_desc);
                    break;
                default:
                    statusText.setText(R.string.not_supported);
                    subtitleText.setText(R.string.not_supported_desc);
                    break;
            }
        }
    }

    private void startBiometricAuth() {
        setLoadingState(true);

        biometricHelper.authenticate(new BiometricHelper.AuthCallback() {
            @Override
            public void onSuccess(String encryptedPayload) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setLoadingState(false);
                        showSignedInState();
                    }
                });
            }

            @Override
            public void onError(int errorCode, @NonNull CharSequence errorMessage) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setLoadingState(false);
                        statusText.setText(R.string.auth_failed);
                        subtitleText.setText(errorMessage);
                    }
                });
            }

            @Override
            public void onFailed() {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setLoadingState(false);
                        statusText.setText(R.string.not_recognized);
                        subtitleText.setText(R.string.try_again);
                    }
                });
            }
        });
    }

    private void setLoadingState(boolean loading) {
        if (loading) {
            signInButton.setEnabled(false);
            signInButton.setAlpha(0.5f);
            progressBar.setVisibility(View.VISIBLE);
            statusText.setText(R.string.authenticating);
            subtitleText.setText("");
        } else {
            signInButton.setEnabled(true);
            signInButton.setAlpha(1.0f);
            progressBar.setVisibility(View.INVISIBLE);
        }
    }

    private void showSignedInState() {
        animateCrossfade(welcomeLayout, signedInLayout);
    }

    private void signOut() {
        statusText.setText(R.string.biometric_ready);
        subtitleText.setText(R.string.tap_to_sign_in);
        animateCrossfade(signedInLayout, welcomeLayout);
    }

    private void animateCrossfade(final View hideView, final View showView) {
        hideView.setAlpha(1f);
        showView.setAlpha(0f);
        showView.setVisibility(View.VISIBLE);

        hideView.animate()
                .alpha(0f)
                .setDuration(250)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        hideView.setVisibility(View.GONE);
                        showView.animate()
                                .alpha(1f)
                                .setDuration(250)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .start();
                    }
                })
                .start();
    }

    @Override
    public void onBackPressed() {
        if (signedInLayout.getVisibility() == View.VISIBLE) {
            signOut();
        } else {
            super.onBackPressed();
        }
    }
}
