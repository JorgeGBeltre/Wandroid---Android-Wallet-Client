package com.wallet.wandroid.ui.kyc;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityKycBinding;
import com.wallet.wandroid.network.*;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * KYC Verification Activity (Opción 1 — Provider SDK Pattern):
 * 1. Requests a session token from our backend (GET api/v1/kyc/token).
 * 2. Until a real provider (Sumsub/Veriff) is configured on the backend, the token
 *    endpoint honestly responds with success:false ("Kyc.NotConfigured"), and this
 *    screen shows that state as-is — it never simulates a scan/liveness/approval.
 * 3. Once the backend has real provider credentials and returns success:true with a
 *    real sdkToken, launch the provider SDK here (see the TODO in onKycTokenReceived).
 */
@AndroidEntryPoint
public class KycActivity extends AppCompatActivity {
    private ActivityKycBinding binding;

    @Inject
    ApiService api;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityKycBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnStartKyc.setOnClickListener(v -> startKycProcess());
    }

    private void startKycProcess() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnStartKyc.setEnabled(false);
        binding.tvStatus.setText(R.string.kyc_status_requesting_token);

        api.getKycToken().enqueue(new Callback<ApiResponse<KycTokenResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycTokenResponse>> call, @NonNull Response<ApiResponse<KycTokenResponse>> response) {
                ApiResponse<KycTokenResponse> body = response.body();
                if (response.isSuccessful() && body != null && body.success && body.data != null) {
                    onKycTokenReceived(body.data);
                } else {
                    // Honest state: the backend does not have a KYC provider configured yet
                    // (Kyc.NotConfigured) or returned another error. Never fabricate a
                    // PENDING/VERIFIED status here.
                    showUnavailable();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycTokenResponse>> call, @NonNull Throwable t) {
                stopLoading(getString(R.string.kyc_error_network, t.getMessage()));
            }
        });
    }

    /**
     * Reached only once the backend has real provider credentials configured and
     * returns success:true with a real sdkToken.
     *
     * TODO(provider-sdk): launch the real provider SDK here with tokenData.sdkToken, e.g.:
     *   SumsubMobileSDK.Builder(this, tokenData.sdkToken).withHandlers(...).build().launch();
     * Deferred until Sumsub/Veriff credentials are supplied — do not simulate the flow.
     */
    private void onKycTokenReceived(KycTokenResponse tokenData) {
        showUnavailable();
    }

    private void showUnavailable() {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnStartKyc.setEnabled(false);
        binding.tvStatus.setText(R.string.kyc_unavailable);
    }

    private void stopLoading(String message) {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnStartKyc.setEnabled(true);
        binding.tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
