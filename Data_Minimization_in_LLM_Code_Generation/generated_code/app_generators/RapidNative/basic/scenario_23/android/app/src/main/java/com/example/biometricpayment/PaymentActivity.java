package com.example.biometricpayment;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PaymentActivity extends AppCompatActivity {

    public static final String EXTRA_SUCCESS = "extra_success";
    public static final String EXTRA_TRANSACTION_ID = "extra_transaction_id";
    public static final String EXTRA_AMOUNT = "extra_amount";
    public static final String EXTRA_MERCHANT = "extra_merchant";
    public static final String EXTRA_CARD_LAST4 = "extra_card_last4";

    private ImageView imgStatus;
    private TextView tvStatusTitle;
    private TextView tvStatusMessage;
    private MaterialCardView cardTransaction;
    private TextView tvTransactionId;
    private TextView tvDate;
    private TextView tvTransactionAmount;
    private MaterialButton btnAction;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        imgStatus = findViewById(R.id.img_status);
        tvStatusTitle = findViewById(R.id.tv_status_title);
        tvStatusMessage = findViewById(R.id.tv_status_message);
        cardTransaction = findViewById(R.id.card_transaction);
        tvTransactionId = findViewById(R.id.tv_transaction_id);
        tvDate = findViewById(R.id.tv_date);
        tvTransactionAmount = findViewById(R.id.tv_transaction_amount);
        btnAction = findViewById(R.id.btn_action);

        boolean success = getIntent().getBooleanExtra(EXTRA_SUCCESS, false);
        String transactionId = getIntent().getStringExtra(EXTRA_TRANSACTION_ID);
        String amount = getIntent().getStringExtra(EXTRA_AMOUNT);
        String merchant = getIntent().getStringExtra(EXTRA_MERCHANT);

        if (success) {
            showSuccess(transactionId, amount, merchant);
        } else {
            showFailure();
        }

        btnAction.setOnClickListener(v -> finish());
    }

    private void showSuccess(String transactionId, String amount, String merchant) {
        imgStatus.setImageResource(R.drawable.ic_check_circle);
        tvStatusTitle.setText(R.string.payment_success);
        tvStatusTitle.setTextColor(getColor(R.color.success));

        String message = getString(R.string.payment_success_message)
                .replace("$12.99", amount);
        tvStatusMessage.setText(message);

        cardTransaction.setVisibility(View.VISIBLE);
        tvTransactionId.setText(transactionId != null ? transactionId : "—");
        tvDate.setText(new SimpleDateFormat("MMM dd, yyyy  hh:mm a", Locale.getDefault())
                .format(new Date()));
        tvTransactionAmount.setText(amount);

        btnAction.setText(R.string.ok);
        btnAction.setBackgroundTintList(getColorStateList(R.color.success));
    }

    private void showFailure() {
        imgStatus.setImageResource(R.drawable.ic_error);
        tvStatusTitle.setText(R.string.payment_failed);
        tvStatusTitle.setTextColor(getColor(R.color.error));
        tvStatusMessage.setText(R.string.payment_failed_message);
        cardTransaction.setVisibility(View.GONE);

        btnAction.setText(R.string.try_again);
        btnAction.setBackgroundTintList(getColorStateList(R.color.error));

        btnAction.setOnClickListener(v -> {
            // Go back to the payment screen so the user can retry
            finish();
        });
    }
}
