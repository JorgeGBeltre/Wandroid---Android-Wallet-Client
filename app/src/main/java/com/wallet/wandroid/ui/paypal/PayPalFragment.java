package com.wallet.wandroid.ui.paypal;

import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.wallet.wandroid.databinding.FragmentPaypalBinding;
import com.wallet.wandroid.network.*;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * PayPal Fragment:
 * 1. User enters amount and clicks "Pay with PayPal"
 * 2. Backend creates a PayPal order and returns the approval URL
 * 3. App opens that URL in a WebView
 * 4. When PayPal redirects to our return_url, we capture the order
 */
@AndroidEntryPoint
public class PayPalFragment extends Fragment {
    private static final String RETURN_URL = "https://yourapp.com/paypal/success";
    private static final String CANCEL_URL = "https://yourapp.com/paypal/cancel";

    private FragmentPaypalBinding binding;

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentPaypalBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.webView.setVisibility(View.GONE);

        binding.btnPayWithPaypal.setOnClickListener(v -> {
            String amountStr = binding.etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                Toast.makeText(requireContext(), "Enter an amount", Toast.LENGTH_SHORT).show();
                return;
            }
            double amount = Double.parseDouble(amountStr);
            // Demo mode: simulate the full approve + capture flow locally.
            if (tokenManager.isDemoMode()) {
                Toast.makeText(requireContext(),
                        String.format("Payment captured! $%.2f USD (demo)", amount),
                        Toast.LENGTH_LONG).show();
                binding.etAmount.setText("");
                return;
            }
            createPayPalOrder(amount);
        });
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
                    Toast.makeText(requireContext(), "Could not create PayPal order", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<ApiResponse<PayPalOrderResponse>> call, @NonNull Throwable t) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressWarnings("SetJavaScriptEnabled")
    private void openPayPalWebView(String url, String orderId) {
        binding.webView.setVisibility(View.VISIBLE);
        binding.webView.getSettings().setJavaScriptEnabled(true);
        binding.webView.getSettings().setDomStorageEnabled(true);

        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String loadingUrl = request.getUrl().toString();
                if (loadingUrl.startsWith(RETURN_URL)) {
                    // User approved — capture the order
                    binding.webView.setVisibility(View.GONE);
                    capturePayPalOrder(orderId);
                    return true;
                }
                if (loadingUrl.startsWith(CANCEL_URL)) {
                    binding.webView.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Payment cancelled", Toast.LENGTH_SHORT).show();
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
                                Toast.makeText(requireContext(),
                                        String.format("Payment captured! $%.2f %s", capture.amount, capture.currency),
                                        Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(requireContext(), "Payment capture failed", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(requireContext(), "Payment capture failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<PayPalCaptureResponse>> call, @NonNull Throwable t) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
