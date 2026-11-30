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
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.gson.Gson;
import com.wallet.wandroid.databinding.ActivityPhoneAuthBinding;
import com.wallet.wandroid.network.AcceptTermsRequest;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.CompleteSignupRequest;
import com.wallet.wandroid.network.SendVerificationOtpRequest;
import com.wallet.wandroid.network.SignupPhoneRequest;
import com.wallet.wandroid.network.SignupSessionResponse;
import com.wallet.wandroid.network.VerifyOtpRequest;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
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
    private String activeSessionToken;
    private String activeEmail;
    private String activePhone;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPhoneAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        activeSessionToken = savedInstanceState != null
                ? savedInstanceState.getString("activeSessionToken", getIntent().getStringExtra("sessionToken"))
                : getIntent().getStringExtra("sessionToken");
        activeEmail = savedInstanceState != null
                ? savedInstanceState.getString("activeEmail", getIntent().getStringExtra("email"))
                : getIntent().getStringExtra("email");
        if (savedInstanceState != null) {
            activePhone = savedInstanceState.getString("activePhone");
            mVerificationId = savedInstanceState.getString("mVerificationId");
            if (savedInstanceState.getBoolean("otpFieldsVisible", false)) {
                showOtpFields();
            }
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvBackToLogin.setOnClickListener(v -> finish());
        binding.btnSendSms.setOnClickListener(v -> sendVerificationCode());
        binding.btnVerifyOtp.setOnClickListener(v -> verifyOtpCode());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (activeSessionToken != null) outState.putString("activeSessionToken", activeSessionToken);
        if (activeEmail != null) outState.putString("activeEmail", activeEmail);
        if (activePhone != null) outState.putString("activePhone", activePhone);
        if (mVerificationId != null) outState.putString("mVerificationId", mVerificationId);
        if (binding != null) {
            outState.putBoolean("otpFieldsVisible", binding.tilOtp.getVisibility() == View.VISIBLE);
        }
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("[\\s()-]", "");
        if (cleaned.isEmpty()) return "";
        if (!cleaned.startsWith("+")) {
            cleaned = "+1" + cleaned;
        }
        return cleaned;
    }

    private void sendVerificationCode() {
        String phone = normalizePhone(binding.etPhone.getText() != null ? binding.etPhone.getText().toString() : "");
        if (phone.length() < 8) {
            Toast.makeText(this, "Ingresa un número de teléfono válido", Toast.LENGTH_SHORT).show();
            return;
        }

        activePhone = phone;
        setLoading(true);

        // 1. Register / initiate phone verification session on the backend (dispatches Twilio SMS when configured)
        if (activeSessionToken != null && !activeSessionToken.isEmpty()) {
            apiService.sendVerificationPhone(new SendVerificationOtpRequest(activeSessionToken, activeEmail, phone, "PHONE"))
                    .enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                                if (response.body().data.sessionToken != null) {
                                    activeSessionToken = response.body().data.sessionToken;
                                }
                                startOptionalFirebaseVerification(phone);
                            } else {
                                setLoading(false);
                                Toast.makeText(PhoneAuthActivity.this, parseError(response), Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            setLoading(false);
                            Toast.makeText(PhoneAuthActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            apiService.signupPhone(new SignupPhoneRequest(phone, phone, null))
                    .enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                                activeSessionToken = response.body().data.sessionToken;
                                startOptionalFirebaseVerification(phone);
                            } else {
                                setLoading(false);
                                Toast.makeText(PhoneAuthActivity.this, parseError(response), Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            setLoading(false);
                            Toast.makeText(PhoneAuthActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        }
    }

    private void startOptionalFirebaseVerification(String phone) {
        try {
            PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                    .setPhoneNumber(phone)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(this)
                    .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                        @Override
                        public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            signInWithFirebaseAndVerifyBackend(credential, null);
                        }

                        @Override
                        public void onVerificationFailed(@NonNull FirebaseException e) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            // Backend SMS OTP session is already active; fall back cleanly to manual backend OTP entry
                            Log.w(TAG, "Firebase PhoneAuth unavailable, using backend SMS OTP", e);
                            setLoading(false);
                            showOtpFields();
                            Toast.makeText(PhoneAuthActivity.this, "Ingresa el código SMS enviado a tu teléfono.", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onCodeSent(@NonNull String verificationId, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                            if (binding == null || isFinishing() || isDestroyed()) return;
                            setLoading(false);
                            mVerificationId = verificationId;
                            showOtpFields();
                            Toast.makeText(PhoneAuthActivity.this, "Código SMS enviado.", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .build();
            PhoneAuthProvider.verifyPhoneNumber(options);
        } catch (Exception e) {
            setLoading(false);
            showOtpFields();
            Toast.makeText(this, "Ingresa el código SMS enviado a tu teléfono.", Toast.LENGTH_SHORT).show();
        }
    }

    private void verifyOtpCode() {
        String code = binding.etOtp.getText() != null ? binding.etOtp.getText().toString().trim() : "";
        if (code.isEmpty()) {
            Toast.makeText(this, "Ingresa el código OTP", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        if (mVerificationId != null) {
            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(mVerificationId, code);
            signInWithFirebaseAndVerifyBackend(credential, code);
        } else {
            verifyWithBackendOtpOrToken(code);
        }
    }

    private void signInWithFirebaseAndVerifyBackend(PhoneAuthCredential credential, String typedOtpFallback) {
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (binding == null || isFinishing() || isDestroyed()) return;
            if (task.isSuccessful()) {
                FirebaseUser firebaseUser = mAuth.getCurrentUser();
                if (firebaseUser != null) {
                    firebaseUser.getIdToken(false).addOnCompleteListener(tokenTask -> {
                        if (binding == null || isFinishing() || isDestroyed()) return;
                        if (tokenTask.isSuccessful() && tokenTask.getResult() != null && tokenTask.getResult().getToken() != null) {
                            verifyWithBackendOtpOrToken(tokenTask.getResult().getToken());
                        } else if (typedOtpFallback != null && !typedOtpFallback.isEmpty()) {
                            verifyWithBackendOtpOrToken(typedOtpFallback);
                        } else {
                            setLoading(false);
                            Toast.makeText(this, "No se pudo obtener el token de verificación.", Toast.LENGTH_LONG).show();
                        }
                    });
                    return;
                }
            }
            // If the user entered the backend Twilio OTP rather than a Firebase SMS code, verify directly against backend
            if (typedOtpFallback != null && !typedOtpFallback.isEmpty()) {
                verifyWithBackendOtpOrToken(typedOtpFallback);
            } else {
                setLoading(false);
                Toast.makeText(this, "Código inválido o expirado.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void verifyWithBackendOtpOrToken(String otpOrFirebaseJwt) {
        VerifyOtpRequest verifyReq = new VerifyOtpRequest(
                activeSessionToken, activeEmail, activePhone, "PHONE", otpOrFirebaseJwt);

        apiService.verifyVerificationPhone(verifyReq).enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    SignupSessionResponse state = response.body().data;
                    if (state != null && state.sessionToken != null) {
                        activeSessionToken = state.sessionToken;
                    }
                    if (state != null && !state.termsAccepted) {
                        acceptTermsAndComplete();
                    } else {
                        completeBackendSignup();
                    }
                } else {
                    setLoading(false);
                    String msg = (response.body() != null && response.body().message != null)
                            ? response.body().message : parseError(response);
                    Toast.makeText(PhoneAuthActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(PhoneAuthActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void acceptTermsAndComplete() {
        AcceptTermsRequest termsReq = new AcceptTermsRequest(activeSessionToken, activeEmail, "1.0", "1.0");
        apiService.acceptTerms(termsReq).enqueue(new Callback<ApiResponse<SignupSessionResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<SignupSessionResponse>> call, Response<ApiResponse<SignupSessionResponse>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    completeBackendSignup();
                } else {
                    setLoading(false);
                    Toast.makeText(PhoneAuthActivity.this, parseError(response), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<SignupSessionResponse>> call, Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(PhoneAuthActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void completeBackendSignup() {
        CompleteSignupRequest request = new CompleteSignupRequest(activeSessionToken, activeEmail);
        apiService.completeSignup(request).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthResponse>> call, Response<ApiResponse<AuthResponse>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().success && response.body().data != null) {
                    AuthResponse auth = response.body().data;
                    tokenManager.saveSession(
                            auth.accessToken,
                            auth.refreshToken,
                            auth.userId,
                            auth.email,
                            auth.fullName,
                            auth.kycStatus
                    );
                    com.wallet.wandroid.util.AppLockManager.notifyUnlocked();
                    Toast.makeText(PhoneAuthActivity.this, "¡Bienvenido!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(PhoneAuthActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    String msg = (response.body() != null && response.body().message != null)
                            ? response.body().message : parseError(response);
                    Toast.makeText(PhoneAuthActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthResponse>> call, Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(PhoneAuthActivity.this, "Fallo al completar inicio de sesión: " + t.getMessage(), Toast.LENGTH_LONG).show();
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
        return "Error en el servidor (" + response.code() + ").";
    }

    private void showOtpFields() {
        if (binding == null) return;
        binding.tilPhone.setVisibility(View.GONE);
        binding.btnSendSms.setVisibility(View.GONE);
        binding.tilOtp.setVisibility(View.VISIBLE);
        binding.btnVerifyOtp.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        if (binding == null) return;
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSendSms.setEnabled(!loading);
        binding.btnVerifyOtp.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
