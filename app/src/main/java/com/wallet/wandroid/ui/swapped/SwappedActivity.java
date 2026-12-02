package com.wallet.wandroid.ui.swapped;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.net.Uri;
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
import com.wallet.wandroid.databinding.ActivitySwappedBinding;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.SwappedModels;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.Locale;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class SwappedActivity extends AppCompatActivity {

    private ActivitySwappedBinding binding;
    private boolean isBuyMode = true;

    @Inject
    ApiService api;

    @Inject
    TokenManager tokenManager;

    public static class SwappedJsBridge {
        private final java.lang.ref.WeakReference<SwappedActivity> activityRef;

        public SwappedJsBridge(SwappedActivity activity) {
            this.activityRef = new java.lang.ref.WeakReference<>(activity);
        }

        @JavascriptInterface
        public void onOrderData(String orderDataJson) {
            SwappedActivity act = activityRef.get();
            if (act == null || act.isFinishing() || act.isDestroyed()) return;
            act.runOnUiThread(() -> {
                if (act.binding == null || act.isFinishing() || act.isDestroyed()) return;
                if (!isTrustedSwappedUrl(act.binding.webView.getUrl())) return;
                act.handleSwappedOrderData(orderDataJson);
            });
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

    public static boolean isTrustedSwappedUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return false;
        try {
            java.net.URI uri = new java.net.URI(rawUrl.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.US) : "";
            return "https".equalsIgnoreCase(scheme)
                    && (host.equals("swapped.com") || host.endsWith(".swapped.com"));
        } catch (Exception e) {
            return false;
        }
    }

    private void setupViews() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.tabSegmentedControl.setOnTabSelectedListener((index, title) -> {
            boolean shouldBeBuy = (index == 0);
            if (isBuyMode != shouldBeBuy) {
                isBuyMode = shouldBeBuy;
                loadActiveRamp();
            }
        });

        binding.btnRetry.setOnClickListener(v -> loadActiveRamp());
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebView webView = binding.webView;
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);

        webView.addJavascriptInterface(new SwappedJsBridge(this), "SwappedAndroidBridge");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress >= 90 && binding != null) {
                    binding.loadingContainer.setVisibility(View.GONE);
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String targetUrl = request != null && request.getUrl() != null
                        ? request.getUrl().toString() : "";
                if (!isTrustedSwappedUrl(targetUrl)) {
                    if (request != null && request.isForMainFrame()) {
                        showError("Redirección bloqueada hacia un dominio externo no autorizado.");
                    }
                    return true;
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (binding == null) return;
                binding.errorContainer.setVisibility(View.GONE);
                binding.loadingContainer.setVisibility(View.VISIBLE);
                binding.tvLoadingMessage.setText(isBuyMode ? "Cargando Swapped On-Ramp..." : "Cargando Swapped Off-Ramp...");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (binding == null) return;
                binding.loadingContainer.setVisibility(View.GONE);
                if (!isTrustedSwappedUrl(url)) {
                    return;
                }

                // Restrict postMessage forwarding strictly to https://*.swapped.com origins
                String jsListener = "(function() {" +
                        "  window.addEventListener('message', function(event) {" +
                        "    if (!event || typeof event.origin !== 'string') return;" +
                        "    if (!/^https:\\/\\/([a-z0-9-]+\\.)?swapped\\.com$/i.test(event.origin)) return;" +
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
                if (binding != null && request.isForMainFrame()) {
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
            showError("La compra/venta con Swapped.com no está disponible en modo demo.");
            return;
        }

        if (isBuyMode) {
            SwappedModels.SwappedGetWidgetUrlRequest req = new SwappedModels.SwappedGetWidgetUrlRequest(
                    "ETH", null, "USD", 100.0);

            api.getSwappedOnrampUrl(req).enqueue(new Callback<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>>() {
                @Override
                public void onResponse(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call,
                                       @NonNull Response<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> response) {
                    if (binding == null || isFinishing() || isDestroyed()) return;
                    if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                        String signedUrl = response.body().data.url;
                        if (isTrustedSwappedUrl(signedUrl)) {
                            binding.webView.loadUrl(signedUrl);
                        } else {
                            showError("URL de Swapped no válida o proveedor no configurado.");
                        }
                    } else {
                        showError("El proveedor de compra/venta aún no está configurado en el servidor.");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call, @NonNull Throwable t) {
                    if (binding == null || isFinishing() || isDestroyed()) return;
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
                    if (binding == null || isFinishing() || isDestroyed()) return;
                    if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                        String signedUrl = response.body().data.url;
                        if (isTrustedSwappedUrl(signedUrl)) {
                            binding.webView.loadUrl(signedUrl);
                        } else {
                            showError("URL de Swapped no válida o proveedor no configurado.");
                        }
                    } else {
                        showError("El proveedor de compra/venta aún no está configurado en el servidor.");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> call, @NonNull Throwable t) {
                    if (binding == null || isFinishing() || isDestroyed()) return;
                    showError("Error de conexión: " + t.getMessage());
                }
            });
        }
    }

    private void showError(String message) {
        if (binding == null) return;
        binding.loadingContainer.setVisibility(View.GONE);
        binding.errorContainer.setVisibility(View.VISIBLE);
        binding.tvErrorMessage.setText(message);
    }

    private void handleSwappedOrderData(String orderDataJson) {
        Toast.makeText(this, "Orden procesada en Swapped.com", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (binding != null && binding.webView.canGoBack()) {
            binding.webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (binding != null && binding.webView != null) {
            binding.webView.destroy();
        }
        binding = null;
        super.onDestroy();
    }
}
