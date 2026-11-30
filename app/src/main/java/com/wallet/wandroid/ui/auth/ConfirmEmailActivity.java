package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityConfirmEmailBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.SendVerificationOtpRequest;
import com.wallet.wandroid.network.SignupSessionResponse;
import com.wallet.wandroid.presentation.viewmodel.ConfirmEmailViewModel;
import com.wallet.wandroid.ui.main.MainActivity;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Collects the 6-digit OTP emailed to the user and confirms it against
 * POST /api/v1/auth/activate. On success the account is activated, the session is
 * saved by the repository, and the user enters the app. Used by the first-time
 * Google sign-in flow.
 */
@AndroidEntryPoint
public class ConfirmEmailActivity extends AppCompatActivity {

    private static final int OTP_LENGTH = 6;

    @Inject
    ApiService apiService;

    private ActivityConfirmEmailBinding binding;
    private ConfirmEmailViewModel viewModel;
    private final StringBuilder otpBuilder = new StringBuilder();
    private CountDownTimer timer;
    private String email;
    private String sessionToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityConfirmEmailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(ConfirmEmailViewModel.class);

        email = getIntent().getStringExtra("email");
        if (email == null) email = "";
        sessionToken = savedInstanceState != null
                ? savedInstanceState.getString("sessionToken", getIntent().getStringExtra("sessionToken"))
                : getIntent().getStringExtra("sessionToken");
        binding.tvSubtitle.setText(getString(R.string.confirm_email_sent_to, email));

        binding.btnBack.setOnClickListener(v -> finish());

        setupKeyboard();
        startTimer();

        binding.btnConfirm.setOnClickListener(v -> {
            if (otpBuilder.length() < OTP_LENGTH) {
                Toast.makeText(this, R.string.confirm_email_enter_code, Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.verifyEmail(email, otpBuilder.toString());
        });

        viewModel.getVerifyState().observe(this, resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case LOADING:
                    setLoading(true);
                    break;
                case SUCCESS:
                    setLoading(false);
                    Toast.makeText(this, R.string.confirm_email_verified, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    break;
                case ERROR:
                    setLoading(false);
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                    otpBuilder.setLength(0);
                    updateOtpViews();
                    break;
            }
        });
    }

    private void setLoading(boolean loading) {
        if (binding != null) binding.btnConfirm.setEnabled(!loading);
    }

    private void setupKeyboard() {
        GridLayout grid = binding.keyboardGrid;
        int count = grid.getChildCount();
        for (int i = 0; i < count; i++) {
            View view = grid.getChildAt(i);
            view.setOnClickListener(v -> {
                if (view instanceof TextView) {
                    String value = ((TextView) view).getText().toString();
                    // Only digits count toward the code (ignore the "." key).
                    if (value.length() == 1 && Character.isDigit(value.charAt(0)) && otpBuilder.length() < OTP_LENGTH) {
                        otpBuilder.append(value);
                        updateOtpViews();
                    }
                } else {
                    // Backspace key (FrameLayout with an icon).
                    if (otpBuilder.length() > 0) {
                        otpBuilder.deleteCharAt(otpBuilder.length() - 1);
                        updateOtpViews();
                    }
                }
            });
        }
    }

    private void updateOtpViews() {
        if (binding == null) return;
        String code = otpBuilder.toString();
        TextView[] cells = {
                binding.tvOtp1, binding.tvOtp2, binding.tvOtp3,
                binding.tvOtp4, binding.tvOtp5, binding.tvOtp6
        };
        for (int i = 0; i < cells.length; i++) {
            cells[i].setText(i < code.length() ? String.valueOf(code.charAt(i)) : "");
        }
    }

    private void startTimer() {
        if (timer != null) {
            timer.cancel();
        }
        timer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                int seconds = (int) (millisUntilFinished / 1000);
                binding.tvTimer.setText(String.format(java.util.Locale.US, "00:%02d", seconds));
            }

            @Override
            public void onFinish() {
                if (binding == null || isFinishing() || isDestroyed()) return;
                binding.tvTimer.setText(R.string.confirm_email_resend);
                binding.tvTimer.setEnabled(true);
                binding.tvTimer.setOnClickListener(v -> {
                    if (binding == null || isFinishing() || isDestroyed()) return;
                    binding.tvTimer.setEnabled(false);
                    binding.tvTimer.setText("Enviando…");
                    apiService.resendVerification(new SendVerificationOtpRequest(sessionToken, email, null, "EMAIL"))
                            .enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
                                @Override
                                public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                                    if (binding == null || isFinishing() || isDestroyed()) return;
                                    binding.tvTimer.setEnabled(true);
                                    if (response.isSuccessful() && (response.body() == null || response.body().success)) {
                                        if (response.body() != null
                                                && response.body().data != null
                                                && response.body().data.sessionToken != null
                                                && !response.body().data.sessionToken.isEmpty()) {
                                            sessionToken = response.body().data.sessionToken;
                                        }
                                        binding.tvTimer.setOnClickListener(null);
                                        Toast.makeText(ConfirmEmailActivity.this, "Código reenviado a tu correo.", Toast.LENGTH_SHORT).show();
                                        startTimer();
                                    } else {
                                        binding.tvTimer.setText(R.string.confirm_email_resend);
                                        String errMsg = (response.body() != null && response.body().message != null)
                                                ? response.body().message
                                                : "No se pudo reenviar el código (" + response.code() + ").";
                                        Toast.makeText(ConfirmEmailActivity.this, errMsg, Toast.LENGTH_LONG).show();
                                    }
                                }

                                @Override
                                public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                                    if (binding == null || isFinishing() || isDestroyed()) return;
                                    binding.tvTimer.setEnabled(true);
                                    binding.tvTimer.setText(R.string.confirm_email_resend);
                                    Toast.makeText(ConfirmEmailActivity.this, "Error al reenviar código: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                });
            }
        }.start();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (sessionToken != null) {
            outState.putString("sessionToken", sessionToken);
        }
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
