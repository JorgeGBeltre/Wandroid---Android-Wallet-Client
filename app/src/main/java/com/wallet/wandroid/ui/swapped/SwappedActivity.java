package com.wallet.wandroid.ui.swapped;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivitySwappedBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.SwappedModels;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class SwappedActivity extends AppCompatActivity {

    private ActivitySwappedBinding binding;
    private boolean isBuyMode = true; // true = on-ramp (buy), false = off-ramp (sell)

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    public static class SwappedJsBridge {
        private final SwappedActivity activity;

        public SwappedJsBridge(SwappedActivity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void onOrderData(String orderDataJson) {
            activity.runOnUiThread(() -> activity.handleSwappedOrderData(orderDataJson));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySwappedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupViews();
        setupWebView();
        loadActiveRamp();
    }

    private void setupViews() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnTabBuy.setOnClickListener(v -> {
            if (!isBuyMode) {
                isBuyMode = true;
                updateTabsUI();
                loadActiveRamp();
            }
        });

        binding.btnTabSell.setOnClickListener(v -> {
            if (isBuyMode) {
                isBuyMode = false;
                updateTabsUI();
                loadActiveRamp();
            }
        });

        binding.btnRetry.setOnClickListener(v -> loadActiveRamp());
    }

    private void updateTabsUI() {
        int colorAccent = getResources().getColor(R.color.accent);
        int colorTransparent = getResources().getColor(R.color.transparent);
        int colorWhite = getResources().getColor(R.color.white);
        int colorSecondary = getResources().getColor(R.color.textSecondary);

        if (isBuyMode) {
            binding.btnTabBuy.setBackgroundTintList(ColorStateList.valueOf(colorAccent));
            binding.btnTabBuy.setTextColor(colorWhite);

            binding.btnTabSell.setBackgroundTintList(ColorStateList.valueOf(colorTransparent));
            binding.btnTabSell.setTextColor(colorSecondary);
        } else {
            binding.btnTabSell.setBackgroundTintList(ColorStateList.valueOf(colorAccent));
            binding.btnTabSell.setTextColor(colorWhite);

            binding.btnTabBuy.setBackgroundTintList(ColorStateList.valueOf(colorTransparent));
            binding.btnTabBuy.setTextColor(colorSecondary);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebView webView = binding.webView;
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setDatabaseEnabled(true);

        webView.addJavascriptInterface(new SwappedJsBridge(this), "SwappedAndroidBridge");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress >= 90) {
                    binding.loadingContainer.setVisibility(View.GONE);
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                binding.errorContainer.setVisibility(View.GONE);
                binding.loadingContainer.setVisibility(View.VISIBLE);
                binding.tvLoadingMessage.setText(isBuyMode ? "Cargando Swapped On-Ramp..." : "Cargando Swapped Off-Ramp...");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                binding.loadingContainer.setVisibility(View.GONE);

                // Inject event listener for Swapped postMessages
                String jsListener = "(function() {" +
                        "  window.addEventListener('message', function(event) {" +
                        "    if (event.data && event.data.type === 'SWAPPED_ORDER_DATA') {" +
                        "      if (window.SwappedAndroidBridge) {" +
                        "        window.SwappedAndroidBridge.onOrderData(JSON.stringify(event.data));" +
                        "      }" +
                        "    }" +
                        "  });" +
                        "})();";
                view.evaluateJavascript(jsListener, null);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    binding.loadingContainer.setVisibility(View.GONE);
                    binding.errorContainer.setVisibility(View.VISIBLE);
                    binding.tvErrorMessage.setText("Error al cargar Swapped: " + error.getDescription());
                }
            }
        });
    }

    private void loadActiveRamp() {
        binding.errorContainer.setVisibility(View.GONE);
        binding.loadingContainer.setVisibility(View.VISIBLE);
        binding.tvLoadingMessage.setText("Obteniendo URL firmada de Swapped...");

        if (tokenManager.isDemoMode()) {
            String demoUrl = isBuyMode
                    ? "https://widget.swapped.com/?apiKey=pk_live_demo&currencyCode=ETH"
                    : "https://widget.swapped.com/sell?apiKey=pk_live_demo&currencyCode=ETH";
            binding.webView.loadUrl(demoUrl);
            return;
        }

        if (isBuyMode) {
            SwappedModels.SwappedGetWidgetUrlRequest req = new SwappedModels.SwappedGetWidgetUrlRequest(
                    "ETH", null, "USD", 100.0);

            api.getSwappedOnrampUrl(req).enqueue(new Callback<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>>() {
                @Override
                public void onResponse(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call,
                                       @NonNull Response<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                        String signedUrl = response.body().data.url;
                        binding.webView.loadUrl(signedUrl);
                    } else {
                        showError("No se pudo iniciar la sesión de On-Ramp");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call, @NonNull Throwable t) {
                    showError("Error de conexión: " + t.getMessage());
                }
            });
        } else {
            SwappedModels.SwappedGetOfframpWidgetUrlRequest req = new SwappedModels.SwappedGetOfframpWidgetUrlRequest(
                    "ETH", "USD");

            api.getSwappedOfframpUrl(req).enqueue(new Callback<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>>() {
                @Override
                public void onResponse(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call,
                                       @NonNull Response<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                        String signedUrl = response.body().data.url;
                        binding.webView.loadUrl(signedUrl);
                    } else {
                        showError("No se pudo iniciar la sesión de Off-Ramp");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call, @NonNull Throwable t) {
                    showError("Error de conexión: " + t.getMessage());
                }
            });
        }
    }

    private void showError(String message) {
        binding.loadingContainer.setVisibility(View.GONE);
        binding.errorContainer.setVisibility(View.VISIBLE);
        binding.tvErrorMessage.setText(message);
    }

    private void handleSwappedOrderData(String orderDataJson) {
        Toast.makeText(this, "Orden procesada en Swapped.com", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (binding.webView.canGoBack()) {
            binding.webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (binding.webView != null) {
            binding.webView.destroy();
        }
        super.onDestroy();
    }
}
