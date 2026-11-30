package com.wallet.wandroid.ui.kyc;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityKycBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.KycStatusResponse;
import com.wallet.wandroid.network.KycSubmitRequest;
import com.wallet.wandroid.network.KycTokenResponse;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * KYC Verification Activity:
 * 1. Queries live status via GET api/v1/kyc/status so verified/rejected/pending users see real state.
 * 2. When starting verification, requests a provider SDK token via GET api/v1/kyc/token (Sumsub WebSDK).
 * 3. When the backend is configured for manual review (Kyc.NotConfigured), offers an honest manual
 *    document submission dialog wired to POST api/v1/kyc/submit so an administrator can review and approve.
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

        loadCurrentStatus();
    }

    private void loadCurrentStatus() {
        if (tokenManager.isDemoMode()) {
            renderStatus("APPROVED", null);
            return;
        }
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnStartKyc.setEnabled(false);

        api.getKycStatus().enqueue(new Callback<ApiResponse<KycStatusResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycStatusResponse>> call,
                                   @NonNull Response<ApiResponse<KycStatusResponse>> response) {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                ApiResponse<KycStatusResponse> body = response.body();
                if (response.isSuccessful() && body != null && body.success && body.data != null) {
                    if (body.data.status != null) {
                        tokenManager.setKycStatus(body.data.status);
                    }
                    renderStatus(body.data.status, body.data.rejectionReason);
                } else {
                    renderStatus(tokenManager.getKycStatus(), null);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycStatusResponse>> call, @NonNull Throwable t) {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                renderStatus(tokenManager.getKycStatus(), null);
            }
        });
    }

    private void renderStatus(String rawStatus, String rejectionReason) {
        if (binding == null) return;
        String status = rawStatus != null ? rawStatus.trim().toUpperCase() : "PENDING";

        if ("APPROVED".equals(status) || "VERIFIED".equals(status)) {
            binding.tvStatus.setText(R.string.kyc_status_approved);
            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.success));
            binding.btnStartKyc.setText(R.string.settings_verified);
            binding.btnStartKyc.setEnabled(false);
        } else if ("REJECTED".equals(status)) {
            String msg = getString(R.string.kyc_status_rejected);
            if (rejectionReason != null && !rejectionReason.trim().isEmpty()) {
                msg = msg + "\n" + rejectionReason.trim();
            }
            binding.tvStatus.setText(msg);
            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.error));
            binding.btnStartKyc.setText(R.string.kyc_retry_button);
            binding.btnStartKyc.setEnabled(true);
        } else {
            binding.tvStatus.setText(R.string.kyc_status_idle);
            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
            binding.btnStartKyc.setText(R.string.kyc_start_button);
            binding.btnStartKyc.setEnabled(true);
        }
    }

    private void startKycProcess() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnStartKyc.setEnabled(false);
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        binding.tvStatus.setText(R.string.kyc_status_requesting_token);

        api.getKycToken().enqueue(new Callback<ApiResponse<KycTokenResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycTokenResponse>> call,
                                   @NonNull Response<ApiResponse<KycTokenResponse>> response) {
                if (binding == null) return;
                ApiResponse<KycTokenResponse> body = response.body();
                if (response.isSuccessful() && body != null && body.success && body.data != null
                        && body.data.sdkToken != null && !body.data.sdkToken.isEmpty()) {
                    onKycTokenReceived(body.data);
                } else {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnStartKyc.setEnabled(true);
                    binding.tvStatus.setText(R.string.kyc_status_idle);
                    showManualKycDialog();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycTokenResponse>> call, @NonNull Throwable t) {
                if (binding == null) return;
                stopLoading(getString(R.string.kyc_error_network, t.getMessage()));
            }
        });
    }

    private void onKycTokenReceived(KycTokenResponse tokenData) {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnStartKyc.setEnabled(true);

        String sdkUrl = "https://sdk.sumsub.com/websdk/p/" + android.net.Uri.encode(tokenData.sdkToken);
        android.net.Uri uri = android.net.Uri.parse(sdkUrl);
        androidx.browser.customtabs.CustomTabsIntent intent = new androidx.browser.customtabs.CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build();
        try {
            intent.launchUrl(this, uri);
            binding.tvStatus.setText(R.string.kyc_status_in_progress);
        } catch (Exception e) {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, uri));
        }
    }

    private void showManualKycDialog() {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        String[] labels = {
                getString(R.string.kyc_doc_type_id),
                getString(R.string.kyc_doc_type_passport),
                getString(R.string.kyc_doc_type_license)
        };
        String[] codes = {"NATIONAL_ID", "PASSPORT", "DRIVERS_LICENSE"};

        Spinner spinnerType = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
        spinnerType.setAdapter(adapter);
        container.addView(spinnerType);

        TextInputLayout tilDocNumber = new TextInputLayout(this);
        LinearLayout.LayoutParams tilParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tilParams.topMargin = pad / 2;
        tilDocNumber.setLayoutParams(tilParams);
        tilDocNumber.setHint(getString(R.string.kyc_manual_doc_number_hint));

        TextInputEditText etDocNumber = new TextInputEditText(tilDocNumber.getContext());
        tilDocNumber.addView(etDocNumber);
        container.addView(tilDocNumber);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.kyc_manual_dialog_title)
                .setMessage(R.string.kyc_manual_dialog_message)
                .setView(container)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.kyc_manual_submit, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String docNumber = etDocNumber.getText() != null ? etDocNumber.getText().toString().trim() : "";
            if (docNumber.length() < 4 || !docNumber.matches("^[A-Za-z0-9\\-\\s]{4,64}$")) {
                tilDocNumber.setError(getString(R.string.kyc_manual_doc_required));
                return;
            }
            tilDocNumber.setError(null);
            btn.setEnabled(false);

            String selectedCode = codes[spinnerType.getSelectedItemPosition()];
            submitManualKyc(selectedCode, docNumber, dialog, btn, tilDocNumber);
        }));

        dialog.show();
    }

    private void submitManualKyc(String docType, String docNumber, AlertDialog dialog,
                                 View positiveButton, TextInputLayout tilDocNumber) {
        binding.progressBar.setVisibility(View.VISIBLE);
        api.submitKyc(new KycSubmitRequest(docType, docNumber)).enqueue(new Callback<ApiResponse<KycStatusResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycStatusResponse>> call,
                                   @NonNull Response<ApiResponse<KycStatusResponse>> response) {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                ApiResponse<KycStatusResponse> body = response.body();
                if (response.isSuccessful() && body != null && body.success) {
                    String newStatus = (body.data != null && body.data.status != null) ? body.data.status : "PENDING";
                    tokenManager.setKycStatus(newStatus);
                    dialog.dismiss();
                    binding.tvStatus.setTextColor(ContextCompat.getColor(KycActivity.this, R.color.warning));
                    binding.tvStatus.setText(R.string.kyc_status_submitted);
                    binding.btnStartKyc.setEnabled(true);
                    Toast.makeText(KycActivity.this, R.string.kyc_status_submitted, Toast.LENGTH_LONG).show();
                } else {
                    positiveButton.setEnabled(true);
                    String msg = (body != null && body.message != null)
                            ? body.message : getString(R.string.state_error_message);
                    tilDocNumber.setError(msg);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycStatusResponse>> call, @NonNull Throwable t) {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                positiveButton.setEnabled(true);
                tilDocNumber.setError(getString(R.string.kyc_error_network, t.getMessage()));
            }
        });
    }

    private void stopLoading(String message) {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnStartKyc.setEnabled(true);
        binding.tvStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
