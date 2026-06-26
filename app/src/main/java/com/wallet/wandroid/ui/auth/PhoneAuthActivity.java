package com.wallet.wandroid.ui.auth;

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

import java.util.concurrent.TimeUnit;

public class PhoneAuthActivity extends AppCompatActivity {
    private static final String TAG = "PhoneAuthActivity";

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
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Teléfono verificado en Firebase. API requerida para sesión Backend.", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Error de OTP: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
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
