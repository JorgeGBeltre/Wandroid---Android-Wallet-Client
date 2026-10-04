package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.wallet.wandroid.databinding.ActivityPhoneAuthBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.CompleteSignupRequest;
import com.wallet.wandroid.network.SignupPhoneRequest;
import com.wallet.wandroid.network.SignupSessionResponse;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.TokenManager;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class PhoneAuthActivity extends AppCompatActivity {
    private static final String TAG = "PhoneAuthActivity";

    @Inject
    ApiService apiService;

    @Inject
    TokenManager tokenManager;

    private ActivityPhoneAuthBinding binding;
    private FirebaseAuth mAuth;
    private String mVerificationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPhoneAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        binding.btnSendSms.setOnClickListener(v -> sendVerificationCode());
        binding.btnVerifyOtp.setOnClickListener(v -> verifyOtpCode());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void sendVerificationCode() {
        String phoneNumber = binding.etPhone.getText().toString().trim();

        if (phoneNumber.isEmpty()) {
            Toast.makeText(this, "Ingresa un número de teléfono válido", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        // Auto-retrieval or Instant verification
                        signInWithPhoneAuthCredential(credential);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        setLoading(false);
                        Toast.makeText(PhoneAuthActivity.this, "Error de verificación: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        Log.e(TAG, "onVerificationFailed", e);
                    }

                    @Override
                    public void onCodeSent(@NonNull String verificationId,
                                           @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        setLoading(false);
                        mVerificationId = verificationId;
                        Toast.makeText(PhoneAuthActivity.this, "Código SMS enviado.", Toast.LENGTH_SHORT).show();
                        showOtpFields();
                    }
                })
                .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void verifyOtpCode() {
        String code = binding.etOtp.getText().toString().trim();
        if (code.isEmpty() || mVerificationId == null) {
            Toast.makeText(this, "Ingresa el código OTP", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(mVerificationId, code);
        signInWithPhoneAuthCredential(credential);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String phoneNumber = binding.etPhone.getText().toString().trim();
                        if (phoneNumber.isEmpty() && mAuth.getCurrentUser() != null) {
                            phoneNumber = mAuth.getCurrentUser().getPhoneNumber();
                        }
                        String sessionToken = getIntent().getStringExtra("sessionToken");
                        String email = getIntent().getStringExtra("email");

                        authenticateWithBackend(phoneNumber, sessionToken, email);
                    } else {
                        setLoading(false);
                        Toast.makeText(this, "Error de OTP: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void authenticateWithBackend(String phoneNumber, String sessionToken, String email) {
        if (sessionToken != null && !sessionToken.isEmpty()) {
            completeBackendSignup(sessionToken, email);
            return;
        }

        SignupPhoneRequest signupRequest = new SignupPhoneRequest(phoneNumber, phoneNumber, null);
        apiService.signupPhone(signupRequest).enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                    String activeSessionToken = response.body().data.sessionToken;
                    completeBackendSignup(activeSessionToken, null);
                } else {
                    setLoading(false);
                    Toast.makeText(PhoneAuthActivity.this, "Error al registrar sesión en el servidor.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                setLoading(false);
                Toast.makeText(PhoneAuthActivity.this, "Fallo de conexión con el servidor: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void completeBackendSignup(String sessionToken, String email) {
        CompleteSignupRequest request = new CompleteSignupRequest(sessionToken, email);
        apiService.completeSignup(request).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                    AuthResponse auth = response.body().data;
                    tokenManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.userId,
                            auth.email,
                            auth.fullName
                    );
                    Toast.makeText(PhoneAuthActivity.this, "¡Bienvenido!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(PhoneAuthActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(PhoneAuthActivity.this, "Error al activar la cuenta en el servidor.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                setLoading(false);
                Toast.makeText(PhoneAuthActivity.this, "Fallo al completar inicio de sesión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showOtpFields() {
        binding.tilPhone.setVisibility(View.GONE);
        binding.btnSendSms.setVisibility(View.GONE);
        binding.tilOtp.setVisibility(View.VISIBLE);
        binding.btnVerifyOtp.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSendSms.setEnabled(!loading);
        binding.btnVerifyOtp.setEnabled(!loading);
    }
}
