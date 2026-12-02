package com.wallet.wandroid.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.wallet.wandroid.databinding.ActivityForgotPasswordBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.ForgotPasswordRequest;
import com.wallet.wandroid.network.ResetPasswordRequest;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class ForgotPasswordActivity extends AppCompatActivity {

    @Inject
    ApiService apiService;

    private ActivityForgotPasswordBinding binding;
    private boolean codeSent = false;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
        binding.btnReset.setOnClickListener(v -> {
            if (!codeSent) {
                requestResetCode();
            } else {
                submitNewPassword();
            }
        });
    }

    private void requestResetCode() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Por favor ingresa un correo válido", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        apiService.forgotPassword(new ForgotPasswordRequest(email)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                if (response.isSuccessful()) {
                    codeSent = true;
                    binding.etEmail.setEnabled(false);
                    binding.tilOtp.setVisibility(View.VISIBLE);
                    binding.tilNewPassword.setVisibility(View.VISIBLE);
                    binding.tilConfirmPassword.setVisibility(View.VISIBLE);
                    binding.tvSubtitle.setText("Ingresa el código enviado a tu correo y define tu nueva contraseña.");
                    binding.btnReset.setText("Restablecer contraseña");
                    Toast.makeText(ForgotPasswordActivity.this,
                            "Si el correo existe, se ha enviado un código de 6 dígitos.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(ForgotPasswordActivity.this, parseError(response), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(ForgotPasswordActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    public static boolean meetsPasswordPolicy(String pwd) {
        if (pwd == null || pwd.length() < 8 || pwd.length() > 128) return false;
        boolean hasUpper = false, hasLower = false, hasDigit = false, hasSpecial = false;
        for (int i = 0; i < pwd.length(); i++) {
            char c = pwd.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }
        return hasUpper && hasLower && hasDigit && hasSpecial;
    }

    private void submitNewPassword() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String code = binding.etOtp.getText() != null ? binding.etOtp.getText().toString().trim() : "";
        String newPwd = binding.etNewPassword.getText() != null ? binding.etNewPassword.getText().toString() : "";
        String confirmPwd = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString() : "";

        if (code.length() != 6) {
            Toast.makeText(this, "Ingresa el código de 6 dígitos", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!meetsPasswordPolicy(newPwd)) {
            Toast.makeText(this,
                    "La contraseña debe tener 8-128 caracteres e incluir mayúscula, minúscula, número y símbolo.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!newPwd.equals(confirmPwd)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        apiService.resetPassword(new ResetPasswordRequest(email, code, newPwd)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                if (response.isSuccessful() && (response.body() == null || response.body().success)) {
                    Toast.makeText(ForgotPasswordActivity.this,
                            "Contraseña actualizada con éxito. Inicia sesión.", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    String err = (response.body() != null && response.body().message != null)
                            ? response.body().message
                            : parseError(response);
                    Toast.makeText(ForgotPasswordActivity.this, err, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(ForgotPasswordActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private String parseError(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                String json = response.errorBody().string();
                ApiResponse<?> apiRes = gson.fromJson(json, ApiResponse.class);
                if (apiRes != null && apiRes.message != null) {
                    return apiRes.message;
                }
            }
        } catch (Exception ignored) {
        }
        return "No se pudo procesar la solicitud (" + response.code() + ").";
    }

    private void setLoading(boolean loading) {
        if (binding == null) return;
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnReset.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
