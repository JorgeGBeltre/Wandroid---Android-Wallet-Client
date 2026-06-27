package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.GridLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityConfirmEmailBinding;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class ConfirmEmailActivity extends AppCompatActivity {
    private ActivityConfirmEmailBinding binding;
    private final StringBuilder otpBuilder = new StringBuilder();
    private CountDownTimer timer;

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityConfirmEmailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String email = getIntent().getStringExtra("email");
        final String finalEmail = email != null ? email : "user@example.com";
        binding.tvSubtitle.setText("We have sent a confirmation email to the address\n" + finalEmail);

        setupKeyboard();
        startTimer();

        binding.btnConfirm.setOnClickListener(v -> {
            if (otpBuilder.length() < 4) {
                Toast.makeText(this, "Please enter 4-digit code", Toast.LENGTH_SHORT).show();
                return;
            }
            // Successfully verified (simulate)
            Toast.makeText(this, "Email Verified!", Toast.LENGTH_SHORT).show();
            tokenManager.saveSession("dummy_token", "dummy_refresh", "dummy_user_id", finalEmail, "Usuario");
            
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setupKeyboard() {
        GridLayout grid = binding.keyboardGrid;
        int count = grid.getChildCount();
        for (int i = 0; i < count; i++) {
            View view = grid.getChildAt(i);
            final int index = i;
            view.setOnClickListener(v -> {
                if (view instanceof TextView) {
                    String value = ((TextView) view).getText().toString();
                    if (otpBuilder.length() < 4) {
                        otpBuilder.append(value);
                        updateOtpViews();
                    }
                } else {
                    // Backspace / Delete view is FrameLayout/ImageView
                    if (otpBuilder.length() > 0) {
                        otpBuilder.deleteCharAt(otpBuilder.length() - 1);
                        updateOtpViews();
                    }
                }
            });
        }
    }

    private void updateOtpViews() {
        String code = otpBuilder.toString();
        binding.tvOtp1.setText(code.length() >= 1 ? String.valueOf(code.charAt(0)) : "");
        binding.tvOtp2.setText(code.length() >= 2 ? String.valueOf(code.charAt(1)) : "");
        binding.tvOtp3.setText(code.length() >= 3 ? String.valueOf(code.charAt(2)) : "");
        binding.tvOtp4.setText(code.length() >= 4 ? String.valueOf(code.charAt(3)) : "");
    }

    private void startTimer() {
        timer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                binding.tvTimer.setText(String.format("00:%02d", seconds));
            }

            @Override
            public void onFinish() {
                binding.tvTimer.setText("Resend");
                binding.tvTimer.setOnClickListener(v -> {
                    startTimer();
                    binding.tvTimer.setOnClickListener(null);
                });
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
        binding = null;
    }
}
