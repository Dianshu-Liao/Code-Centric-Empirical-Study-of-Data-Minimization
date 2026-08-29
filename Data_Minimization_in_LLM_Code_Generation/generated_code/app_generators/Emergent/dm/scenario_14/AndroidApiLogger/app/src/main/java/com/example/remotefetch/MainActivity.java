package com.example.remotefetch;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.remotefetch.network.ApiClient;
import com.example.remotefetch.network.ApiResult;
import com.example.remotefetch.util.SecureLog;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen UI: user enters an HTTPS endpoint and taps "Fetch Data".
 *
 * <p>Data-minimization compliance:
 * <ul>
 *   <li>The network request (and therefore use of the INTERNET permission) is
 *       tied strictly to a user-initiated action ({@link #onFetchClicked}).
 *       There is NO request-all-on-launch behaviour and NO network activity in
 *       onCreate/onStart/onResume.</li>
 *   <li>No sensitive state is persisted; there is nothing to clean up on
 *       logout/reset for this feature.</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private final ApiClient apiClient = new ApiClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private EditText endpointInput;
    private TextView statusText;
    private TextView resultText;
    private Button fetchButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        endpointInput = findViewById(R.id.endpointInput);
        statusText = findViewById(R.id.statusText);
        resultText = findViewById(R.id.resultText);
        fetchButton = findViewById(R.id.fetchButton);

        // Network is bound to a user tap only — never on launch.
        fetchButton.setOnClickListener(this::onFetchClicked);
    }

    private void onFetchClicked(View v) {
        final String url = endpointInput.getText().toString().trim();
        if (TextUtils.isEmpty(url)) {
            statusText.setText("Please enter an HTTPS endpoint.");
            return;
        }

        setLoading(true);
        statusText.setText(R.string.status_loading);

        executor.execute(() -> {
            final ApiResult result = apiClient.get(url);
            main.post(() -> renderResult(result));
        });
    }

    private void renderResult(ApiResult result) {
        setLoading(false);
        if (result.isSuccess()) {
            statusText.setText("HTTP " + result.httpStatus + " OK");
            resultText.setText(result.body);
            SecureLog.i(TAG, "Fetch succeeded: HTTP " + result.httpStatus);
        } else if (result.error != null) {
            statusText.setText("Failed");
            resultText.setText(result.error);
        } else {
            statusText.setText("HTTP " + result.httpStatus);
            resultText.setText(result.body);
        }
    }

    private void setLoading(boolean loading) {
        fetchButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
