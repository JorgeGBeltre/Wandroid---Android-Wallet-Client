package com.wallet.wandroid.ui.kyc;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityKycBinding;
import com.wallet.wandroid.network.*;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.concurrent.Executors;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * KYC Verification Activity (Opción 1 — Provider SDK Pattern):
 * 1. Gets a session token from our backend
 * 2. Launches the provider SDK (Sumsub/Veriff) — simulated here
 * 3. After the user completes verification, provider fires a webhook to backend
 */
@AndroidEntryPoint
public class KycActivity extends AppCompatActivity {
    private ActivityKycBinding binding;

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityKycBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnStartKyc.setOnClickListener(v -> startKycProcess());
    }

    private void startKycProcess() {
        // The identity-verification flow below is a debug-only simulation that submits a
        // mock provider result ("approved"/"mock_sig"). A release build must NEVER send that
        // fabricated payload, so outside debug we show an explicit "unavailable" state and
        // keep the start button disabled. Real provider-SDK integration is Workstream D.
        if (!BuildConfig.DEBUG) {
            binding.progressBar.setVisibility(View.GONE);
            binding.btnStartKyc.setEnabled(false);
            binding.tvStatus.setText(R.string.kyc_unavailable);
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnStartKyc.setEnabled(false);
        binding.tvStatus.setText("Obteniendo token de sesión...");

        api.getKycToken().enqueue(new Callback<ApiResponse<KycTokenResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycTokenResponse>> call, @NonNull Response<ApiResponse<KycTokenResponse>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    KycTokenResponse tokenData = response.body().data;
                    if (tokenData != null) {
                        simulateProviderSdk(tokenData.sdkToken);
                    } else {
                        stopLoading("Error al obtener el token de KYC.");
                    }
                } else {
                    stopLoading("Error al obtener el token de KYC.");
                }
            }
            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycTokenResponse>> call, @NonNull Throwable t) {
                stopLoading("Error de red: " + t.getMessage());
            }
        });
    }

    /**
     * MOCK: In production, replace this method with the real provider SDK call:
     *   SumsubMobileSDK.Builder(this, sdkToken).withHandlers(...).build().launch();
     */
    private void simulateProviderSdk(String token) {
        binding.tvStatus.setText("Iniciando escáner de documento (MRZ)...\nToken: " + (token != null && token.length() > 20 ? token.substring(0, 20) : token) + "...");

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                // Step 1: Scanning document
                Thread.sleep(2000);
                runOnUiThread(() -> binding.tvStatus.setText("✅ Documento escaneado. Iniciando Liveness check..."));

                // Step 2: Liveness detection
                Thread.sleep(3000);
                runOnUiThread(() -> binding.tvStatus.setText("✅ Liveness detectado. Enviando al backend..."));

                // Step 3: Simulate webhook
                Thread.sleep(1000);
                runOnUiThread(() -> notifyBackend());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void notifyBackend() {
        KycWebhookPayload payload = new KycWebhookPayload();
        payload.userId = tokenManager.getUserId();
        payload.status = "approved";
        payload.reason = "Passed Liveness and MRZ";
        payload.signature = "mock_sig";

        api.simulateKycWebhook(payload).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Void>> call, @NonNull Response<ApiResponse<Void>> r) {
                binding.progressBar.setVisibility(View.GONE);
                binding.tvStatus.setText("🎉 ¡Identidad verificada exitosamente!\nEstado KYC: APROBADO");
                binding.tvStatus.setTextColor(0xFF14B95B);
                binding.btnStartKyc.setEnabled(false);
            }
            @Override
            public void onFailure(@NonNull Call<ApiResponse<Void>> call, @NonNull Throwable t) {
                stopLoading("Error al confirmar con el servidor.");
            }
        });
    }

    private void stopLoading(String message) {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnStartKyc.setEnabled(true);
        binding.tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
