package com.wallet.wandroid.ui.paypal;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityPaypalBinding;
import com.wallet.wandroid.network.*;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class PayPalActivity extends AppCompatActivity {
    // App deep-link return URLs — the in-app WebView intercepts these to detect approval/cancel.
    // The scheme is registered in AndroidManifest.xml (.ui.paypal.PayPalActivity intent-filter).
    // TODO(release): production return URLs (verified https App Link domain instead of a custom scheme).
    private static final String RETURN_URL = "wandroid://paypal/success";
    private static final String CANCEL_URL = "wandroid://paypal/cancel";

    private ActivityPaypalBinding binding;

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPaypalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.webView.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);

        binding.btnBack.setOnClickListener(v -> finish());

        // Quick amount chips listeners
        binding.chip50.setOnClickListener(v -> selectAmount("50", binding.chip50));
        binding.chip250.setOnClickListener(v -> selectAmount("250", binding.chip250));
        binding.chip500.setOnClickListener(v -> selectAmount("500", binding.chip500));
        binding.chip1000.setOnClickListener(v -> selectAmount("1000", binding.chip1000));

        binding.btnPayWithPaypal.setOnClickListener(v -> {
            String amountStr = binding.etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Por favor ingrese un monto", Toast.LENGTH_SHORT).show();
                return;
            }
            double amount = Double.parseDouble(amountStr);
            if (tokenManager.isDemoMode()) {
                Toast.makeText(this,
                        String.format("¡Pago completado! Recarga de $%.2f USD con PayPal (demo)", amount),
                        Toast.LENGTH_LONG).show();
                binding.etAmount.setText("");
                finish();
                return;
            }
            createPayPalOrder(amount);
        });
    }

    private void selectAmount(String amount, TextView selectedChip) {
        binding.etAmount.setText(amount);
        
        // Reset all chips backgrounds
        binding.chip50.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip50.setTextColor(getResources().getColor(R.color.textSecondary));
        
        binding.chip250.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip250.setTextColor(getResources().getColor(R.color.textSecondary));
        
        binding.chip500.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip500.setTextColor(getResources().getColor(R.color.textSecondary));
        
        binding.chip1000.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip1000.setTextColor(getResources().getColor(R.color.textSecondary));

        // Select chip
        selectedChip.setBackgroundResource(R.drawable.bg_amount_chip_selected);
        selectedChip.setTextColor(getResources().getColor(R.color.textPrimary));
    }

    private void createPayPalOrder(double amount) {
        binding.progressBar.setVisibility(View.VISIBLE);
        PayPalCreateOrderRequest req = new PayPalCreateOrderRequest(amount, "USD", "WalletApp Top-Up");
        req.returnUrl = RETURN_URL;
        req.cancelUrl = CANCEL_URL;

        api.createPayPalOrder(req).enqueue(new Callback<ApiResponse<PayPalOrderResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<PayPalOrderResponse>> call, @NonNull Response<ApiResponse<PayPalOrderResponse>> response) {
                binding.progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    PayPalOrderResponse order = response.body().data;
                    String approvalUrl = order.approvalUrl;
                    String orderId = order.orderId;
                    openPayPalWebView(approvalUrl, orderId);
                } else {
                    Toast.makeText(PayPalActivity.this, "No se pudo crear la orden de PayPal", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<ApiResponse<PayPalOrderResponse>> call, @NonNull Throwable t) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(PayPalActivity.this, "Error de red: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void openPayPalWebView(String url, String orderId) {
        binding.webView.setVisibility(View.VISIBLE);
        binding.webView.getSettings().setJavaScriptEnabled(true);
        binding.webView.getSettings().setDomStorageEnabled(true);

        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String loadingUrl = request.getUrl().toString();
                if (loadingUrl.startsWith(RETURN_URL)) {
                    binding.webView.setVisibility(View.GONE);
                    capturePayPalOrder(orderId);
                    return true;
                }
                if (loadingUrl.startsWith(CANCEL_URL)) {
                    binding.webView.setVisibility(View.GONE);
                    Toast.makeText(PayPalActivity.this, "Pago cancelado", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            }
        });
        binding.webView.loadUrl(url);
    }

    private void capturePayPalOrder(String orderId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        api.capturePayPalOrder(new PayPalCaptureRequest(orderId))
                .enqueue(new Callback<ApiResponse<PayPalCaptureResponse>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<PayPalCaptureResponse>> call, @NonNull Response<ApiResponse<PayPalCaptureResponse>> response) {
                        binding.progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            PayPalCaptureResponse capture = response.body().data;
                            if (capture != null && capture.success) {
                                Toast.makeText(PayPalActivity.this,
                                        String.format("¡Pago capturado! $%.2f %s", capture.amount, capture.currency),
                                        Toast.LENGTH_LONG).show();
                                finish();
                            } else {
                                Toast.makeText(PayPalActivity.this, "Error al capturar el pago", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(PayPalActivity.this, "Error al capturar el pago", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<PayPalCaptureResponse>> call, @NonNull Throwable t) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(PayPalActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
