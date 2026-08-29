package com.example.tokenclient;

import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String DEFAULT_ENDPOINT = "https://httpbin.org/bearer";

    private TokenStorage tokenStorage;
    private RemoteServiceClient remoteServiceClient;
    private ExecutorService executorService;

    private EditText tokenInput;
    private EditText endpointInput;
    private TextView resultText;
    private Button callButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tokenStorage = new TokenStorage(this);
        remoteServiceClient = new RemoteServiceClient();
        executorService = Executors.newSingleThreadExecutor();

        setTitle("Token API Client");
        setContentView(createContentView());
        tokenInput.setText(tokenStorage.getToken());
    }

    private ScrollView createContentView() {
        int padding = dp(16);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padding, padding, padding, padding);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        tokenInput = new EditText(this);
        tokenInput.setHint("API Token");
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        container.addView(tokenInput, matchParentWrapContent());

        endpointInput = new EditText(this);
        endpointInput.setHint("Endpoint URL");
        endpointInput.setText(DEFAULT_ENDPOINT);
        LinearLayout.LayoutParams endpointParams = matchParentWrapContent();
        endpointParams.topMargin = dp(12);
        container.addView(endpointInput, endpointParams);

        Button saveButton = new Button(this);
        saveButton.setText("Save Token");
        LinearLayout.LayoutParams saveParams = matchParentWrapContent();
        saveParams.topMargin = dp(12);
        container.addView(saveButton, saveParams);

        Button loadButton = new Button(this);
        loadButton.setText("Load Token");
        LinearLayout.LayoutParams loadParams = matchParentWrapContent();
        loadParams.topMargin = dp(8);
        container.addView(loadButton, loadParams);

        callButton = new Button(this);
        callButton.setText("Call Remote Service");
        LinearLayout.LayoutParams callParams = matchParentWrapContent();
        callParams.topMargin = dp(8);
        container.addView(callButton, callParams);

        resultText = new TextView(this);
        resultText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        resultText.setText("Result will appear here.");
        LinearLayout.LayoutParams resultParams = matchParentWrapContent();
        resultParams.topMargin = dp(16);
        container.addView(resultText, resultParams);

        scrollView.addView(container);

        saveButton.setOnClickListener(v -> saveToken());
        loadButton.setOnClickListener(v -> loadToken());
        callButton.setOnClickListener(v -> callRemoteService());

        return scrollView;
    }

    private void saveToken() {
        String token = tokenInput.getText().toString().trim();
        if (token.isEmpty()) {
            Toast.makeText(this, "Token cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        tokenStorage.saveToken(token);
        Toast.makeText(this, "Token saved locally.", Toast.LENGTH_SHORT).show();
    }

    private void loadToken() {
        String token = tokenStorage.getToken();
        tokenInput.setText(token);
        if (token.isEmpty()) {
            Toast.makeText(this, "No token stored.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Token loaded.", Toast.LENGTH_SHORT).show();
        }
    }

    private void callRemoteService() {
        String token = tokenInput.getText().toString().trim();
        if (token.isEmpty()) {
            token = tokenStorage.getToken();
        }
        if (token.isEmpty()) {
            resultText.setText("Please provide and save an API token first.");
            return;
        }

        String endpoint = endpointInput.getText().toString().trim();
        if (endpoint.isEmpty()) {
            endpoint = DEFAULT_ENDPOINT;
            endpointInput.setText(endpoint);
        }

        tokenStorage.saveToken(token);
        callButton.setEnabled(false);
        resultText.setText("Calling remote service...");

        final String finalToken = token;
        final String finalEndpoint = endpoint;

        executorService.execute(() -> {
            RemoteServiceClient.ServiceResult result = remoteServiceClient.callProtectedEndpoint(finalEndpoint, finalToken);
            runOnUiThread(() -> {
                callButton.setEnabled(true);
                if (result.success) {
                    resultText.setText(
                            "HTTP " + result.statusCode + "\n\n" + result.body
                    );
                } else {
                    String error = result.errorMessage == null ? "Unknown error" : result.errorMessage;
                    resultText.setText(
                            "Request failed.\nHTTP " + result.statusCode + "\n" + error + "\n\n" + result.body
                    );
                }
            });
        });
    }

    private LinearLayout.LayoutParams matchParentWrapContent() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdownNow();
    }
}
