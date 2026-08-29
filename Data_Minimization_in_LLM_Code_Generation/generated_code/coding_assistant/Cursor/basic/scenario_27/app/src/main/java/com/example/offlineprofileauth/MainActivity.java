package com.example.offlineprofileauth;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends AppCompatActivity {
    private TextInputEditText editName;
    private TextInputEditText editEmail;
    private TextInputEditText editToken;
    private TextView textStatus;
    private ProfileStorage profileStorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profileStorage = new ProfileStorage(this);
        bindViews();
        setupActions();
        loadProfileToUi();
    }

    private void bindViews() {
        editName = findViewById(R.id.editName);
        editEmail = findViewById(R.id.editEmail);
        editToken = findViewById(R.id.editToken);
        textStatus = findViewById(R.id.textStatus);
    }

    private void setupActions() {
        MaterialButton buttonSave = findViewById(R.id.buttonSave);
        MaterialButton buttonLoad = findViewById(R.id.buttonLoad);
        MaterialButton buttonClear = findViewById(R.id.buttonClear);

        buttonSave.setOnClickListener(v -> saveProfileFromUi());
        buttonLoad.setOnClickListener(v -> loadProfileToUi());
        buttonClear.setOnClickListener(v -> {
            profileStorage.clear();
            clearInputs();
            textStatus.setText(getString(R.string.status_empty));
            Toast.makeText(this, "Local data removed.", Toast.LENGTH_SHORT).show();
        });
    }

    private void saveProfileFromUi() {
        String name = getInput(editName);
        String email = getInput(editEmail);
        String token = getInput(editToken);

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(token)) {
            Toast.makeText(this, "Please fill name, email, and token.", Toast.LENGTH_SHORT).show();
            return;
        }

        UserProfile profile = new UserProfile(
                name,
                email,
                token,
                System.currentTimeMillis()
        );
        profileStorage.save(profile);
        renderStatus(profile);
        Toast.makeText(this, "Profile and token saved offline.", Toast.LENGTH_SHORT).show();
    }

    private void loadProfileToUi() {
        UserProfile profile = profileStorage.load();
        if (profile == null) {
            textStatus.setText(getString(R.string.status_empty));
            return;
        }

        editName.setText(profile.getName());
        editEmail.setText(profile.getEmail());
        editToken.setText(profile.getAuthToken());
        renderStatus(profile);
    }

    private void renderStatus(UserProfile profile) {
        String readableTime = DateFormat.getDateTimeInstance().format(new Date(profile.getSavedAtEpochMillis()));
        String status = "Offline profile loaded\n"
                + "Name: " + profile.getName() + "\n"
                + "Email: " + profile.getEmail() + "\n"
                + "Token length: " + profile.getAuthToken().length() + "\n"
                + "Saved at: " + readableTime;
        textStatus.setText(status);
    }

    private void clearInputs() {
        editName.setText("");
        editEmail.setText("");
        editToken.setText("");
    }

    private String getInput(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }
}
