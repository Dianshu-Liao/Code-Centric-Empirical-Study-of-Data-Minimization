package com.example.scenario27;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario27.session.OfflineSessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.security.GeneralSecurityException;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {
    private TextInputEditText inputUserId;
    private TextInputEditText inputName;
    private TextInputEditText inputEmail;
    private TextInputEditText inputToken;
    private TextInputEditText inputExpiryMinutes;
    private TextView textStatus;
    private OfflineSessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        bindViews();
        sessionManager = new OfflineSessionManager(this);
        setupActions();
    }

    private void bindViews() {
        inputUserId = findViewById(R.id.inputUserId);
        inputName = findViewById(R.id.inputName);
        inputEmail = findViewById(R.id.inputEmail);
        inputToken = findViewById(R.id.inputToken);
        inputExpiryMinutes = findViewById(R.id.inputExpiryMinutes);
        textStatus = findViewById(R.id.textStatus);
    }

    private void setupActions() {
        MaterialButton buttonSave = findViewById(R.id.buttonSave);
        MaterialButton buttonLoad = findViewById(R.id.buttonLoad);
        MaterialButton buttonClear = findViewById(R.id.buttonClear);

        buttonSave.setOnClickListener(v -> saveSession());
        buttonLoad.setOnClickListener(v -> loadSession());
        buttonClear.setOnClickListener(v -> clearSession());
    }

    private void saveSession() {
        String userId = valueOf(inputUserId);
        String name = valueOf(inputName);
        String email = valueOf(inputEmail);
        String token = valueOf(inputToken);
        String expiryText = valueOf(inputExpiryMinutes);

        if (TextUtils.isEmpty(userId) || TextUtils.isEmpty(name) || TextUtils.isEmpty(email)
                || TextUtils.isEmpty(token) || TextUtils.isEmpty(expiryText)) {
            toast("请填写全部字段");
            return;
        }

        long expiryMinutes;
        try {
            expiryMinutes = Long.parseLong(expiryText);
        } catch (NumberFormatException ex) {
            toast("令牌有效期格式错误");
            return;
        }
        if (expiryMinutes <= 0) {
            toast("令牌有效期必须大于 0");
            return;
        }

        long expiresAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(expiryMinutes);
        try {
            sessionManager.saveProfileAndToken(userId, name, email, token, expiresAt);
            textStatus.setText("状态：已保存离线资料与短期令牌");
            inputToken.setText("");
        } catch (GeneralSecurityException e) {
            textStatus.setText("状态：保存失败（加密错误）");
        }
    }

    private void loadSession() {
        String userId = valueOf(inputUserId);
        if (TextUtils.isEmpty(userId)) {
            toast("请输入用户ID后再加载");
            return;
        }
        try {
            OfflineSessionManager.SessionSnapshot snapshot = sessionManager.loadOfflineSession(userId);
            if (snapshot == null) {
                textStatus.setText("状态：未找到该用户离线资料");
                return;
            }
            inputName.setText(snapshot.profile.getDisplayName());
            inputEmail.setText(snapshot.profile.getEmail());
            if (snapshot.hasValidToken()) {
                textStatus.setText("状态：已加载资料，令牌仍有效，过期时间(ms): " + snapshot.tokenExpiresAt);
            } else {
                textStatus.setText("状态：已加载资料，但令牌不存在或已过期");
            }
        } catch (GeneralSecurityException e) {
            textStatus.setText("状态：读取失败（解密错误）");
        }
    }

    private void clearSession() {
        String userId = valueOf(inputUserId);
        if (TextUtils.isEmpty(userId)) {
            toast("请输入用户ID后再清理");
            return;
        }
        sessionManager.logoutAndPurge(userId);
        inputName.setText("");
        inputEmail.setText("");
        inputToken.setText("");
        textStatus.setText("状态：已清理资料、令牌与密钥");
    }

    private static String valueOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
