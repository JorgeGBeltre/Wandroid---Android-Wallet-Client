package com.wallet.wandroid.ui.paypal;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.browser.customtabs.CustomTabsIntent;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityPaypalBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.PayPalCaptureRequest;
import com.wallet.wandroid.network.PayPalCaptureResponse;
import com.wallet.wandroid.network.PayPalCreateOrderRequest;
import com.wallet.wandroid.network.PayPalOrderResponse;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.Locale;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class PayPalActivity extends AppCompatActivity {
    private static final String RETURN_URL = "wandroid://paypal/success";
    private static final String CANCEL_URL = "wandroid://paypal/cancel";
    private static final String STATE_PENDING_ORDER_ID = "pending_paypal_order_id";

    private ActivityPaypalBinding binding;
    private String pendingOrderId;

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!tokenManager.isLoggedIn()) {
            Intent loginIntent = new Intent(this, com.wallet.wandroid.ui.auth.LoginActivity.class);
            loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(loginIntent);
            finish();
            return;
        }
        binding = ActivityPaypalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState != null) {
            pendingOrderId = savedInstanceState.getString(STATE_PENDING_ORDER_ID);
        }

        binding.webView.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);

        binding.btnBack.setOnClickListener(v -> finish());

        binding.chip50.setOnClickListener(v -> selectAmount("50", binding.chip50));
        binding.chip250.setOnClickListener(v -> selectAmount("250", binding.chip250));
        binding.chip500.setOnClickListener(v -> selectAmount("500", binding.chip500));
        binding.chip1000.setOnClickListener(v -> selectAmount("1000", binding.chip1000));

        binding.btnPayWithPaypal.setOnClickListener(v -> {
            String amountStr = binding.etAmount.getText() != null
                    ? binding.etAmount.getText().toString().trim() : "";
            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Por favor ingrese un monto", Toast.LENGTH_SHORT).show();
                return;
            }
            double amount;
            try {
                amount = Double.parseDouble(amountStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show();
                return;
            }
            if (amount <= 0) {
                Toast.makeText(this, "El monto debe ser mayor a cero", Toast.LENGTH_SHORT).show();
                return;
            }
            if (tokenManager.isDemoMode()) {
                Toast.makeText(this, "Las recargas con PayPal no están disponibles en modo demo.", Toast.LENGTH_LONG).show();
                return;
            }
            createPayPalOrder(amount);
        });

        handleDeepLinkIntent(getIntent());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingOrderId != null) {
            outState.putString(STATE_PENDING_ORDER_ID, pendingOrderId);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDeepLinkIntent(intent);
    }

    public static boolean isMatchingPayPalReturnToken(String pendingOrderId, String tokenParam) {
        return pendingOrderId != null
                && !pendingOrderId.isEmpty()
                && tokenParam != null
                && pendingOrderId.equals(tokenParam);
    }

    private void handleDeepLinkIntent(Intent intent) {
        if (intent == null || intent.getData() == null || !tokenManager.isLoggedIn()) {
            return;
        }
        Uri data = intent.getData();
        if (!"wandroid".equalsIgnoreCase(data.getScheme()) || !"paypal".equalsIgnoreCase(data.getHost())) {
            return;
        }
        String path = data.getPath() != null ? data.getPath() : "";
        if ("/success".equals(path)) {
            String tokenParam = data.getQueryParameter("token");
            if (pendingOrderId == null || pendingOrderId.isEmpty()) {
                return;
            }
            if (!isMatchingPayPalReturnToken(pendingOrderId, tokenParam)) {
                Toast.makeText(this, "La orden de PayPal no coincide con la solicitud activa.", Toast.LENGTH_LONG).show();
                return;
            }
            String orderToCapture = pendingOrderId;
            pendingOrderId = null;
            capturePayPalOrder(orderToCapture);
        } else if ("/cancel".equals(path)) {
            pendingOrderId = null;
            Toast.makeText(this, "Pago con PayPal cancelado", Toast.LENGTH_SHORT).show();
        }
    }

    private void selectAmount(String amount, TextView selectedChip) {
        binding.etAmount.setText(amount);

        binding.chip50.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip50.setTextColor(getResources().getColor(R.color.textSecondary));

        binding.chip250.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip250.setTextColor(getResources().getColor(R.color.textSecondary));

        binding.chip500.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip500.setTextColor(getResources().getColor(R.color.textSecondary));

        binding.chip1000.setBackgroundResource(R.drawable.bg_amount_chip);
        binding.chip1000.setTextColor(getResources().getColor(R.color.textSecondary));

        selectedChip.setBackgroundResource(R.drawable.bg_amount_chip_selected);
        selectedChip.setTextColor(getResources().getColor(R.color.textPrimary));
    }

    private void createPayPalOrder(double amount) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnPayWithPaypal.setEnabled(false);
        PayPalCreateOrderRequest req = new PayPalCreateOrderRequest(amount, "USD", "WalletApp Top-Up");
        req.returnUrl = RETURN_URL;
        req.cancelUrl = CANCEL_URL;

        String idemKey = java.util.UUID.randomUUID().toString();
        api.createPayPalOrder(idemKey, req).enqueue(new Callback<ApiResponse<PayPalOrderResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<PayPalOrderResponse>> call, @NonNull Response<ApiResponse<PayPalOrderResponse>> response) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                binding.progressBar.setVisibility(View.GONE);
                binding.btnPayWithPaypal.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().success && response.body().data != null) {
                    PayPalOrderResponse order = response.body().data;
                    openPayPalApprovalInBrowser(order.approvalUrl, order.orderId);
                } else {
                    Toast.makeText(PayPalActivity.this, "No se pudo crear la orden de PayPal", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<PayPalOrderResponse>> call, @NonNull Throwable t) {
                if (binding == null || isFinishing() || isDestroyed()) return;
                binding.progressBar.setVisibility(View.GONE);
                binding.btnPayWithPaypal.setEnabled(true);
                Toast.makeText(PayPalActivity.this, "Error de red: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openPayPalApprovalInBrowser(String approvalUrl, String orderId) {
        if (approvalUrl == null || approvalUrl.trim().isEmpty()) {
            Toast.makeText(this, "URL de aprobación de PayPal inválida", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.parse(approvalUrl.trim());
        String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.US) : "";
        if (!"https".equalsIgnoreCase(uri.getScheme()) || (!host.equals("paypal.com") && !host.endsWith(".paypal.com"))) {
            Toast.makeText(this, "Dominio de PayPal no verificado", Toast.LENGTH_LONG).show();
            return;
        }

        pendingOrderId = orderId;
        try {
            CustomTabsIntent customTabsIntent = new CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .build();
            customTabsIntent.launchUrl(this, uri);
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        }
    }

    private void capturePayPalOrder(String orderId) {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);
        String captureIdemKey = "paypal-capture-" + orderId;
        api.capturePayPalOrder(captureIdemKey, new PayPalCaptureRequest(orderId))
                .enqueue(new Callback<ApiResponse<PayPalCaptureResponse>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<PayPalCaptureResponse>> call, @NonNull Response<ApiResponse<PayPalCaptureResponse>> response) {
                        if (binding == null || isFinishing() || isDestroyed()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            PayPalCaptureResponse capture = response.body().data;
                            if (capture != null && capture.success) {
                                Toast.makeText(PayPalActivity.this,
                                        String.format(Locale.US, "¡Pago capturado! $%.2f %s", capture.amount, capture.currency),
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
                        if (binding == null || isFinishing() || isDestroyed()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(PayPalActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
