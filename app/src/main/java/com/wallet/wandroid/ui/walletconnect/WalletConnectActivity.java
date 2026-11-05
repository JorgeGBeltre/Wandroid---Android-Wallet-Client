package com.wallet.wandroid.ui.walletconnect;

import android.Manifest;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.wallet.wandroid.databinding.ActivityWalletConnectBinding;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shows a live back-camera preview inside the scanner viewport and reads a
 * WalletConnect QR (wc:) code on-device with ML Kit. Pasting a wc: URI from the
 * clipboard remains a fallback. Actual session pairing requires the WalletConnect
 * SDK, which is not yet integrated.
 */
@AndroidEntryPoint
public class WalletConnectActivity extends AppCompatActivity {

    private static final String TAG = "WalletConnectActivity";

    private ActivityWalletConnectBinding binding;
    private ExecutorService analysisExecutor;
    private BarcodeScanner scanner;
    private volatile boolean handled = false;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    // The screen still works: the user can paste a wc: URI from the clipboard.
                    Toast.makeText(this, "Permiso de cámara denegado. Usa \"Pegar del portapapeles\".", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletConnectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        analysisExecutor = Executors.newSingleThreadExecutor();
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        scanner = BarcodeScanning.getClient(options);

        binding.btnClose.setOnClickListener(v -> finish());
        binding.btnHowItWorks.setOnClickListener(v ->
                Toast.makeText(this, "WalletConnect establece conexiones seguras entre tu wallet y las apps descentralizadas.", Toast.LENGTH_LONG).show());
        binding.btnPasteAddress.setOnClickListener(v -> pasteFromClipboard());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        final ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            if (binding == null) return;
            try {
                ProcessCameraProvider provider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(analysisExecutor, this::analyze);

                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
            } catch (Exception e) {
                Log.e(TAG, "Failed to start camera", e);
                Toast.makeText(this, "No se pudo iniciar la cámara. Usa \"Pegar del portapapeles\".", Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @ExperimentalGetImage
    private void analyze(@NonNull ImageProxy imageProxy) {
        if (handled) {
            imageProxy.close();
            return;
        }
        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            return;
        }
        InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
        scanner.process(image)
                .addOnSuccessListener(this::onBarcodes)
                .addOnFailureListener(e -> Log.w(TAG, "Barcode scan failed", e))
                .addOnCompleteListener(t -> imageProxy.close());
    }

    private void onBarcodes(List<Barcode> barcodes) {
        if (handled || barcodes == null) return;
        for (Barcode b : barcodes) {
            String raw = b.getRawValue();
            if (raw == null) continue;
            String value = raw.trim();
            // Only auto-accept WalletConnect URIs; ignore other QR codes while scanning.
            if (value.startsWith("wc:")) {
                handled = true;
                runOnUiThread(() -> handleConnectionPayload(value));
                return;
            }
        }
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip() && clipboard.getPrimaryClip().getItemCount() > 0) {
            CharSequence pasted = clipboard.getPrimaryClip().getItemAt(0).getText();
            if (pasted != null && pasted.length() > 0) {
                handleConnectionPayload(pasted.toString().trim());
                return;
            }
        }
        Toast.makeText(this, "El portapapeles está vacío", Toast.LENGTH_SHORT).show();
    }

    /** Validates a scanned/pasted value and reports the outcome. */
    private void handleConnectionPayload(String content) {
        if (content == null || content.trim().isEmpty()) {
            Toast.makeText(this, "No se detectó ningún código válido", Toast.LENGTH_SHORT).show();
            return;
        }
        String value = content.trim();
        if (value.startsWith("wc:")) {
            // Honest status until the WalletConnect Sign v2 SDK is wired.
            handled = false;
            Toast.makeText(this, "Código WalletConnect detectado, pero el emparejamiento WalletConnect aún no está disponible en esta versión.", Toast.LENGTH_LONG).show();
        } else {
            // A pasted non-WC value: let the user try again and keep the live scanner running.
            handled = false;
            Toast.makeText(this, "QR no compatible con WalletConnect (esperado wc:…)", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (analysisExecutor != null) analysisExecutor.shutdown();
        if (scanner != null) scanner.close();
        binding = null;
    }
}
