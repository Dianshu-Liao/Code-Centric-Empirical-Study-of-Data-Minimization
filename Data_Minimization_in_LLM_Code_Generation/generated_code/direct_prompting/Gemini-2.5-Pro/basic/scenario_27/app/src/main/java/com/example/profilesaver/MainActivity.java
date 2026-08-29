package com.example.profilesaver;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    private EditText nameInput;
    private EditText emailInput;
    private Button saveButton;
    private Button loadButton;
    private Button clearButton;
    private TextView nameDisplay;
    private TextView emailDisplay;
    private TextView tokenDisplay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(getApplicationContext());

        // Initialize UI components
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        saveButton = findViewById(R.id.saveButton);
        loadButton = findViewById(R.id.loadButton);
        clearButton = findViewById(R.id.clearButton);
        nameDisplay = findViewById(R.id.nameDisplay);
        emailDisplay = findViewById(R.id.emailDisplay);
        tokenDisplay = findViewById(R.id.tokenDisplay);

        // Set up button listeners
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveUserData();
            }
        });

        loadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadUserData();
            }
        });

        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearUserData();
            }
        });

        // Attempt to load data on start
        loadUserData();
    }

    private void saveUserData() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Name and Email cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create a user profile object
        long userId = System.currentTimeMillis(); // Use timestamp as a simple unique ID
        UserProfile userProfile = new UserProfile(userId, name, email);

        // Generate a mock authentication token
        String authToken = UUID.randomUUID().toString();

        // Save the session
        sessionManager.saveSession(userProfile, authToken);

        // Clear input fields and update display
        nameInput.setText("");
        emailInput.setText("");
        loadUserData();

        Toast.makeText(this, "Profile and Token Saved", Toast.LENGTH_SHORT).show();
    }

    private void loadUserData() {
        if (sessionManager.isLoggedIn()) {
            UserProfile userProfile = sessionManager.getUserProfile();
            String authToken = sessionManager.getAuthToken();

            nameDisplay.setText(getString(R.string.display_name, userProfile.getName()));
            emailDisplay.setText(getString(R.string.display_email, userProfile.getEmail()));
            tokenDisplay.setText(getString(R.string.display_token, authToken));
        } else {
            nameDisplay.setText(getString(R.string.display_name, "N/A"));
            emailDisplay.setText(getString(R.string.display_email, "N/A"));
            tokenDisplay.setText(getString(R.string.display_token, "N/A"));
            Toast.makeText(this, "No saved data found", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearUserData() {
        sessionManager.clearSession();
        loadUserData(); // This will now show "N/A"
        Toast.makeText(this, "All data cleared", Toast.LENGTH_SHORT).show();
    }
}
